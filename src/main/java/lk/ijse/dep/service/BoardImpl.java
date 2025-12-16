package lk.ijse.dep.service;

public class BoardImpl implements Board {
    private final Piece[][] pieces = new Piece[NUM_OF_COL][NUM_OF_ROW];
    private final BoardUI boardUI;


    public BoardImpl(BoardUI boardUI) {
        this.boardUI = boardUI;

        for (int col = 0; col < NUM_OF_COL; col++) {
            for (int row = 0; row < NUM_OF_ROW; row++) {
                pieces[col][row] = Piece.EMPTY;
            }
        }
    }

    public Piece[][] getPieces(){return pieces;}

    @Override
    public BoardUI getBoardUI() {
        return boardUI;
    }

    public int findNextAvailableSpot(int col) {
        for (int row = 0; row < NUM_OF_ROW; row++) {
            if (pieces[col][row] == Piece.EMPTY) {
                return row;
            }
        }
        return -1;
    }

    public boolean isLegalMove(int col) {
        int currentMove = findNextAvailableSpot(col);

        if (currentMove == -1) {
            return false;
        }
            return true;

    }

    @Override
    public boolean existLegalMoves() {
        for (int col = 0; col < NUM_OF_COL; col++) {
            if (isLegalMove(col)) {
                return true;
            }
        }
        return false;
    }


    @Override
    public void updateMove(int col, Piece move) {
        int row = findNextAvailableSpot(col);

        try{
            if (row != -1) {
                pieces[col][row] = move;

            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updateMove(int col,int row, Piece move) {
        pieces[col][row] = move;
    }

    @Override
    public Winner findWinner() {
        for (int col = 0; col < NUM_OF_COL; col++) {
            for (int row = 0; row < NUM_OF_ROW; row++) {
                Piece current = pieces[col][row];
                if (current == Piece.EMPTY) continue;

                if (row <= NUM_OF_ROW - 4 &&
                        current == pieces[col][row + 1] &&
                        current == pieces[col][row + 2] &&
                        current == pieces[col][row + 3]) {
                    return new Winner(current, col, row, col, row + 3);
                }

                if (col <= NUM_OF_COL - 4 &&
                        current == pieces[col + 1][row] &&
                        current == pieces[col + 2][row] &&
                        current == pieces[col + 3][row]) {
                    return new Winner(current, col, row, col + 3, row);
                }

            }
        }
        return new Winner(Piece.EMPTY);
    }
}