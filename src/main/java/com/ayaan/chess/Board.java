package com.ayaan.chess;

public class Board {//Board CLASS
    //instance and class variables
    private static final int BOARD_SIZE = 8;
    private final Piece[][] board;
    private static final String[] BACK_RANK = {"Rook", "Knight", "Bishop", "Queen", "King", "Bishop", "Knight", "Rook"};

    public Board() {//constructor
        board = new Piece[BOARD_SIZE][BOARD_SIZE];

        // Initialize empty array
        for (int i = 0; i < BOARD_SIZE; i++) {
            for (int j = 0; j < BOARD_SIZE; j++) {
                board[i][j] = null;
            }
        }

        for (int i = 0; i < BOARD_SIZE; i++) {
            // add pieces to null array
            board[0][i] = new Piece(BACK_RANK[i], "Black");
            board[1][i] = new Piece("Pawn", "Black");

            board[6][i] = new Piece("Pawn", "White");
            board[7][i] = new Piece(BACK_RANK[i], "White");
        }
    }

    //getter for the piece matrix
    public Piece[][] getBoard() {
        return board;
    }

}//END Board CLASS
