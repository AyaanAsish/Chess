package com.ayaan.chess;//imports
import javax.swing.ImageIcon;
import java.util.Objects;

public class Piece {//com.ayaan.chess.Piece CLASS
    //instance variables
    private final String COLOR;
    private final String TYPE;
    private int[][] moves;
    private int scaleMoves;
    private ImageIcon pieceIcon;
    private int value;
    private boolean hasMoved = false;

    //constructor
    public Piece(String type, String color) {
        COLOR = color;
        TYPE = type;

        //set moves, scale and value according to the type of piece
        switch (type) {
            case "Pawn" -> {
                scaleMoves = 1;
                value = 100;
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_Pawn.png")).getPath().replace("%20", ""));
                    moves = new int[][]{{-1, 0}, {-1, -1}, {-1, 1}, {-2, 0}};
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_Pawn.png")).getPath().replace("%20", ""));
                    moves = new int[][]{{1, 0}, {1, -1}, {1, 1}, {2, 0}};
                }
            }
            case "Rook" -> {
                moves = new int[][]{
                        {-1, 0}, {1, 0}, {0, -1}, {0, 1}
                };
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_Rook.png")).getPath().replace("%20", ""));
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_Rook.png")).getPath().replace("%20", ""));
                }
                scaleMoves = 8;
                value = 500;
            }
            case "Knight" -> {
                moves = new int[][]{
                        {-2, 1}, {-2, -1}, {2, 1}, {2, -1},
                        {1, 2}, {-1, 2}, {1, -2}, {-1, -2}
                };
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_Knight.png")).getPath().replace("%20", ""));
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_Knight.png")).getPath().replace("%20", ""));
                }
                value = 300;
                scaleMoves = 1;
            }
            case "Bishop" -> {
                moves = new int[][]{
                        {-1, -1}, {1, -1}, {-1, 1}, {1, 1}
                };
                scaleMoves = 8;
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_Bishop.png")).getPath().replace("%20", ""));
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_Bishop.png")).getPath().replace("%20", ""));
                }
                value = 300;
            }
            case "Queen" -> {
                moves = new int[][]{
                        {-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}
                };
                scaleMoves = 8;
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_Queen.png")).getPath().replace("%20", ""));
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_Queen.png")).getPath().replace("%20", ""));
                }
                value = 900;
            }
            case "King" -> {
                moves = new int[][]{
                        {-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}, {0, 2}, {0, -2}
                };
                scaleMoves = 1;
                if (color.equals("White")) {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/W_King.png")).getPath().replace("%20", ""));
                } else {
                    pieceIcon = new ImageIcon(Objects.requireNonNull(this.getClass().getResource("/Images/B_King.png")).getPath().replace("%20", ""));
                }
                value = 0;
            }
        }
    }

    //getters and setters
    public String getColor() {
        return COLOR;
    }
    public String getType() {
        return TYPE;
    }
    public int[][] getMoves() {
        return moves;
    }
    public ImageIcon getPieceIcon() {
        return pieceIcon;
    }
    public int getValue() {
        return value;
    }
    public int getScaleMoves() {
        return scaleMoves;
    }
    public boolean hasMoved() {
        return hasMoved;
    }
    public void setHasMoved(boolean hasMoved) {
        this.hasMoved = hasMoved;
    }
    //method to return a copy of object
    public Piece copy() {
        Piece newPiece = new Piece(this.getType(), this.getColor());
        newPiece.setHasMoved(this.hasMoved());
        return newPiece;
    }
}
