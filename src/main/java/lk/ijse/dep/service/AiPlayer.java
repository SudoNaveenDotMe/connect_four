package lk.ijse.dep.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.lang.Math;

public class AiPlayer extends Player {
    public static final int NUM_OF_COLS = 6;
    public static final int NUM_OF_ROWS = 5;
    private static final double c = Math.sqrt(2);
    private static final int ITERATIONS = 100;

    public AiPlayer(Board newBoard) {
        super(newBoard);
    }

    @Override
    public void movePiece(int col) {
        Winner winner;

        // Make root node using current state
        Node root = new Node(board.getPieces(), -1, Piece.BLUE, null);

        // Run MCTS and find best column to move
        Node bestNode = MctsAlgorithm.MCTS(root, ITERATIONS);

        // Suggest the column using best node
        col = bestNode.moveCol;

        // Apply chosan move
        board.updateMove(col, Piece.GREEN);
        board.getBoardUI().update(col, false);

        // Check someone won
        winner = board.findWinner();

        if (winner.getWinningPiece() != Piece.EMPTY && winner != null) {
            board.getBoardUI().notifyWinner(winner);
            System.out.println("Notify Winner");

        } else if (!board.existLegalMoves() && winner != null) {
            board.getBoardUI().notifyWinner(new Winner(Piece.EMPTY));
            System.out.println("Draw");

        }

    }

    //MCT Algorithem

    private static class MctsAlgorithm {
        static Random ran = new Random();

        // UCT
        public static double uctValue(Node node, int parentVisits) {
            if (node.visits == 0) {
                return Double.POSITIVE_INFINITY;
            }
            double exploitation = node.wins / node.visits;
            double exploration = c * Math.sqrt(Math.log(parentVisits) / node.visits);
            return exploitation + exploration;
        }

        // MCT Search loop
        public static Node MCTS(Node root, int iterations) {
            for (int i = 0; i < iterations; i++) {
                Node node = root;
                while (!node.children.isEmpty() && !isTerminal(node.gameState)) {
                    Node bestChild = null;
                    double bestUctValue = Double.NEGATIVE_INFINITY;
                    for (Node child : node.children) {
                        double uctValue = uctValue(child, node.visits);
                        if (uctValue > bestUctValue) {
                            bestUctValue = uctValue;
                            bestChild = child;
                        }
                    }
                    node = bestChild;
                }

                // expand leaf node if not terminal
                if (!isTerminal(node.gameState)) {
                    expandNode(node);
                }

                // random playout from node’s children
                Node nodeToExplore = node;
                if (!node.children.isEmpty()) {
                    nodeToExplore = node.children.get(ran.nextInt(node.children.size()));
                }

                double playoutResult = simulateRandomPlayout(nodeToExplore, Piece.GREEN);

                // update wins
                backPropagate(nodeToExplore, playoutResult, Piece.GREEN);

            }

            // After all iterations choose best child node with best win rate
            Node bestChild = null;
            double bestWinRate = Double.NEGATIVE_INFINITY;
            int bestVisits = -1;
            for (Node child : root.children) {
                double winRate = (child.visits == 0) ? 0.0 : (child.wins / child.visits);
                if (winRate > bestWinRate || (winRate == bestWinRate && child.visits > bestVisits)) {
                    bestWinRate = winRate;
                    bestVisits = child.visits;
                    bestChild = child;
                }
            }
            if (bestChild == null && !root.children.isEmpty()) {
                bestChild = root.children.get(0);
            }
            System.out.println("Best win rate: " + bestWinRate + " (visits: " + bestVisits + ")");
            return bestChild;

        }

        // After we get a random rollout from leaf node(current node) to root walkback up, update every node visits and wins
        private static void backPropagate(Node node, double result, Piece aiPiece) {
            Node temp = node;
            while (temp != null) {
                temp.visits++;

                // add reward
                if (temp.player == aiPiece) {
                    temp.wins += result;

                    // Opponent get score
                } else if (temp.player == getOpponent(aiPiece)) {
                    temp.wins += (1.0 - result);
                } else {
                    temp.wins += result;
                }
                temp = temp.parent;
            }
        }

        // Random playout until terminal state
        private static double simulateRandomPlayout(Node node, Piece aiPiece) {
            Piece[][] tempState = copyBoard(node.gameState);
            Piece currentPlayer = getOpponent(node.player); // next to move

            // If already terminal, return result immediately
            if (isTerminal(tempState)) {
                Piece winner = getWinner(tempState);
                if (winner == aiPiece)
                    return 1.0;
                if (winner == Piece.EMPTY)
                    return 0.5; // draw
                return 0.0;
            }

            // Random moves until game ends
            while (!isTerminal(tempState)) {
                List<Integer> moves = getLegalMoves(tempState);
                int move = moves.get(ran.nextInt(moves.size()));
                makeMoveInPlace(tempState, currentPlayer, move);
                currentPlayer = getOpponent(currentPlayer);
            }

            Piece winner = getWinner(tempState);
            if (winner == aiPiece)
                return 1.0;
            if (winner == Piece.EMPTY)
                return 0.5;
            return 0.0;
        }

        // Copy board state for simulation use
        private static Piece[][] copyBoard(Piece[][] gameState) {
            int cols = gameState.length;
            int rows = (gameState != null && gameState.length > 0 && gameState[0] != null)
                    ? gameState[0].length
                    : 0;
            Piece[][] copy = new Piece[cols][rows];
            for (int i = 0; i < cols; i++) {
                for (int j = 0; j < rows; j++) {
                    copy[i][j] = gameState[i][j];
                }
            }
            return copy;
        }

        // Creates children nodes for all legal moves
        private static void expandNode(Node node) {
            List<Integer> legalMoves = node.getLegalMoves();
            for (int col : legalMoves) {
                boolean exists = false;

                // Prevent duplicating child nodes
                for (Node ch : node.children) {
                    if (ch.moveCol == col) {
                        exists = true;
                        break; // stop checking once found
                    }
                }
                if (exists)
                    continue;

                Piece[][] newState = copyBoard(node.gameState);
                int newMoveCol = col;
                Piece currentPlayer = getOpponent(node.player);
                makeMoveInPlace(newState, currentPlayer, col);
                Node child = new Node(newState, newMoveCol, currentPlayer, node);
                node.children.add(child);
            }
        }

        private static Piece getOpponent(Piece p) {
            if (p == Piece.BLUE)
                return Piece.GREEN;
            if (p == Piece.GREEN)
                return Piece.BLUE;
            return Piece.EMPTY; // for unmatched, but shouldn't happen
        }

        // Terminal when winner OR no more moves
        public static boolean isTerminal(Piece[][] state) {
            return getWinner(state) != null || getLegalMoves(state).isEmpty();
        }

        // Find next empty row in given column
        public static int findNextAvailableSpot(Piece[][] state, int col) {

            for (int i = 0; i < NUM_OF_ROWS; i++) {
                if (state[col][i] == (Piece.EMPTY)) {
                    return i;
                }
            }

            return -1;
        }

        // Collect all columns where a piece can still be dropped
        public static List<Integer> getLegalMoves(Piece[][] state) {
            ArrayList<Integer> availableMoves = new ArrayList<Integer>();
            for (int i = 0; i < NUM_OF_COLS; i++) {
                int spot = findNextAvailableSpot(state, i);
                if (spot == -1) {
                    continue;
                }
                availableMoves.add(i);
            }
            return availableMoves;
        }

        // Apply move directly on board array
        private static void makeMoveInPlace(Piece[][] newState, Piece player, int col) {

            int availableRow = findNextAvailableSpot(newState, col);
            if (availableRow != -1) {
                newState[col][availableRow] = player;
            }
        }

        // Check for winner up & side
        public static Piece getWinner(Piece[][] state) {
            Piece winningPiece;

            for (int col = 0; col < NUM_OF_COLS; col++) {
                for (int row = 0; row < NUM_OF_ROWS; row++) {

                    if (state[col][row] == Piece.EMPTY) {
                        continue;
                    }

                    if (row < NUM_OF_ROWS - 3) {
                        if (state[col][row] == state[col][row + 1] &&
                                state[col][row + 1] == state[col][row + 2] &&
                                state[col][row + 2] == state[col][row + 3]) {
                            if (state[col][row] == Piece.BLUE) {
                                winningPiece = Piece.BLUE;
                                System.out.println("player Win!");
                            } else {
                                winningPiece = Piece.GREEN;
                                System.out.println("Ai Win!");
                            }

                            return winningPiece;
                        }
                    }

                    if (col < NUM_OF_COLS - 3) {
                        if (state[col][row] == state[col + 1][row] &&
                                state[col + 1][row] == state[col + 2][row] &&
                                state[col + 2][row] == state[col + 3][row]) {
                            if (state[col][row] == Piece.BLUE) {
                                winningPiece = Piece.BLUE;
                                System.out.println("player Win!");
                            } else {
                                winningPiece = Piece.GREEN;
                                System.out.println("Ai Win!");
                            }

                            return winningPiece;
                        }
                    }
                }
            }

            // Draw case
            if (getLegalMoves(state).isEmpty())
                return Piece.EMPTY;
            return null; // No winner
        }

    }

    private static class Node {

        Piece[][] gameState;
        Piece player;
        Node parent;
        int moveCol;
        List<Node> children = new ArrayList<Node>();
        int visits = 0;
        double wins = 0;

        public Node(Piece[][] gameState, int moveCol, Piece player, Node parent) {

            // Copy game state
            this.gameState = new Piece[NUM_OF_COLS][NUM_OF_ROWS];
            for (int i = 0; i < gameState.length; i++) {
                for (int j = 0; j < gameState[i].length; j++) {
                    this.gameState[i][j] = gameState[i][j];
                }
            }
            this.moveCol = moveCol;
            this.player = player;
            this.parent = parent;
        }

        // Legal moves node board
        public List<Integer> getLegalMoves() {
            ArrayList<Integer> availableMoves = new ArrayList<Integer>();
            for (int i = 0; i < NUM_OF_COLS; i++) {
                int spot = findNextAvailableSpot(gameState, i);
                if (spot == -1) {
                    continue;
                }
                availableMoves.add(i);
            }
            return availableMoves;
        }

        // Find the row that next piece fall
        public int findNextAvailableSpot(Piece[][] state, int col) {

            for (int i = 0; i < NUM_OF_ROWS; i++) {
                if (state[col][i] == (Piece.EMPTY)) {
                    return i;
                }
            }
            return -1;
        }
    }

}
