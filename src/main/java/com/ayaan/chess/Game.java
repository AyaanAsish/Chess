package com.ayaan.chess;

//imports

import javax.sound.sampled.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.*;
import java.net.Socket;
import java.net.URL;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Objects;

public class Game extends JFrame implements ActionListener {
    // Instance variables
    final Color lBlue = new Color(173, 216, 230);
    final Color lYellow = new Color(250, 228, 122);
    final Color dYellow = new Color(204, 184, 75, 255);
    private JPanel board = new JPanel(new GridLayout(8, 8));
    private JPanel right = new JPanel(new GridBagLayout());
    private GridBagConstraints g = new GridBagConstraints();
    private JSplitPane lR = new JSplitPane();
    private Board b = new Board();
    private JButton[][] clickBoard = new JButton[8][8];
    private int selectedRow = -1;
    private int selectedCol = -1;
    private String currentTurn = "White";
    private boolean flipped = false;
    private int enPassantTargetRow = -1;
    private int enPassantTargetCol = -1;
    private boolean enPassantPossible = false;
    private int playType;// 0 = pnp, 1 = online, 2 = engine, 3 = normal,
    private DefaultTableModel model;
    private JTable movesTable;
    private JScrollPane movesScroll;
    private JLabel name;
    private JLabel oppName;
    private JButton resign;
    private JButton music;
    private JButton offerDraw;
    private JButton engineMove;
    private Clip clip;
    private String[] whiteMoves = new String[0];
    private String[] blackMoves = new String[0];
    private String[] titles = new String[]{"White", "Black"};
    private String playerColor;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread serverListener;

    public Game(int type, String host, int port) {
        playType = type;

        // Set up window
        setBounds(0, 0, 2560, 1664);
        setTitle("Ayaan's Chess");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        Container c = getContentPane();
        c.add(lR);
        board.setBackground(Color.LIGHT_GRAY);
        right.setBackground(lBlue);
        lR.setOrientation(JSplitPane.HORIZONTAL_SPLIT);
        lR.setLeftComponent(board);
        lR.setRightComponent(right);
        lR.setEnabled(false);
        lR.setDividerSize(0);

        // Make board
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                JButton btn = new JButton();
                btn.setOpaque(true);
                btn.setBorder(BorderFactory.createLineBorder(Color.BLACK));
                final int guiRow = i;
                final int guiCol = j;
                btn.addActionListener(e -> handleClick(guiRow, guiCol));
                clickBoard[i][j] = btn;
                board.add(btn);
            }
        }

        // Initialize right panel components
        oppName = new JLabel("Opponent");
        oppName.setFont(new Font("Arial", Font.BOLD, 21));
        name = new JLabel("Player");
        name.setFont(new Font("Arial", Font.BOLD, 21));
        resign = new JButton("Resign");
        resign.addActionListener(this);
        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 2;
        right.add(resign, g);
        offerDraw = new JButton("Offer Draw");
        offerDraw.addActionListener(this);
        g.gridx = 0;
        g.gridy = 5;
        g.gridwidth = 2;
        right.add(offerDraw, g);
        music = new JButton("Music Off");
        music.addActionListener(this);
        g.gridx = 0;
        g.gridy = 6;
        g.gridwidth = 2;
        right.add(music, g);
        engineMove = new JButton("Best Move");
        engineMove.addActionListener(this);

        // Initialize move table before updateBoardUI
        model = new DefaultTableModel(titles, 0);
        movesTable = new JTable(model);
        movesTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        movesScroll = new JScrollPane(movesTable);
        movesScroll.setPreferredSize(new Dimension(100, 650));
        g.fill = GridBagConstraints.BOTH;
        g.gridx = 0;
        g.gridy = 1;
        g.gridwidth = 2;
        g.gridheight = 1;
        g.weightx = 1.0;
        g.weighty = 1.0;
        right.add(movesScroll, g);

        //loads history into the game
        if (playType == 3) {
            try {
                File file = new File("history.txt");
                if (!file.exists()) {
                    JOptionPane.showMessageDialog(this, "Error: History file not found. Starting a new game.");
                    playType = 0;
                    playerColor = "White";
                    flipped = false;
                    updateUI();
                } else {
                    FileReader fr = new FileReader(file);
                    BufferedReader br = new BufferedReader(fr);

                    String whiteMovesLine = br.readLine();
                    String blackMovesLine = br.readLine();
                    br.close();

                    String[] white = (whiteMovesLine == null || whiteMovesLine.trim().isEmpty())
                            ? new String[0]
                            : whiteMovesLine.split(",\\s*");
                    String[] black = (blackMovesLine == null || blackMovesLine.trim().isEmpty())
                            ? new String[0]
                            : blackMovesLine.split(",\\s*");

                    playerColor = "White";
                    b = new Board();
                    currentTurn = "White";
                    flipped = false;
                    whiteMoves = new String[0];
                    blackMoves = new String[0];

                    // Process moves
                    int maxMoves = Math.max(white.length, black.length);
                    boolean validGame = true;
                    for (int i = 0; i < maxMoves; i++) {
                        // White move
                        if (i < white.length && !white[i].isEmpty() && !white[i].matches("1/0|0/1|1/2-1/2")) {
                            int[] move = getMove(white[i]);
                            if (move == null || (!white[i].equals("O-O") && !white[i].equals("O-O-O") && !tryMove(move[0], move[1], move[2], move[3], true, "White", false))) {
                                JOptionPane.showMessageDialog(this, "Invalid White move: " + white[i] + ". Loading up to last valid move.");
                                validGame = false;
                                break;
                            }
                            if (white[i].equals("O-O") || white[i].equals("O-O-O")) {
                                doMove(move);
                            } else {
                                if (move[4] != -1) {
                                    String promotionType = switch (move[4]) {
                                        case 0 -> "Knight";
                                        case 1 -> "Bishop";
                                        case 2 -> "Rook";
                                        default -> "Queen";
                                    };
                                    b.getBoard()[move[2]][move[3]] = new Piece(promotionType, "White");
                                }
                                currentTurn = "Black";
                            }
                        }

                        // Black move
                        if (i < black.length && !black[i].isEmpty() && !black[i].matches("1/0|0/1|1/2-1/2")) {
                            int[] move = getMove(black[i]);
                            if (move == null || (!black[i].equals("O-O") && !black[i].equals("O-O-O") && !tryMove(move[0], move[1], move[2], move[3], true, "Black", false))) {
                                JOptionPane.showMessageDialog(this, "Invalid Black move: " + black[i] + ". Loading up to last valid move.");
                                validGame = false;
                                break;
                            }
                            if (black[i].equals("O-O") || black[i].equals("O-O-O")) {
                                doMove(move);
                            } else {
                                if (move[4] != -1) {
                                    String promotionType = switch (move[4]) {
                                        case 0 -> "Knight";
                                        case 1 -> "Bishop";
                                        case 2 -> "Rook";
                                        default -> "Queen";
                                    };
                                    b.getBoard()[move[2]][move[3]] = new Piece(promotionType, "Black");
                                }
                                currentTurn = "White";
                            }
                        }
                    }

                    // Check for game result
                    boolean gameEnded = false;
                    if (white.length > 0 && Arrays.stream(white).anyMatch(item -> item.contains("1/0") || item.contains("1/2-1/2") || item.contains("0/1"))) {
                        gameEnded = true;
                    }
                    if (black.length > 0 && Arrays.stream(black).anyMatch(item -> item.contains("1/0") || item.contains("1/2-1/2") || item.contains("0/1"))) {
                        gameEnded = true;
                    }

                    // Handle game state
                    if (gameEnded || checkEnd()) {
                        JOptionPane.showMessageDialog(this, "Loaded game is over. You can review it or start a new game.");
                        currentTurn = "done";
                        resign.removeActionListener(this);
                        offerDraw.setText("New Game");
                    } else if (!validGame) {
                        JOptionPane.showMessageDialog(this, "Game loaded up to last valid move. You can continue playing.");
                    }

                    updateUI();
                }
            } catch (Exception e) {
                //default to pass and play
                JOptionPane.showMessageDialog(this, "Error reading history file: " + e.getMessage() + ". Starting a new game.");
                playType = 0;
                playerColor = "White";
                flipped = false;
                b = new Board();
                currentTurn = "White";
                whiteMoves = new String[0];
                blackMoves = new String[0];
                updateUI();
            }
        }

        if (playType == 1) {//set up online play
            try {
                socket = new Socket(host, port);
                out = new PrintWriter(socket.getOutputStream(), true);
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                serverListener = new Thread(this::listenToServer);
                serverListener.start();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Failed to connect to server: " + e.getMessage());
                dispose();
                new ChessApp();
                return;
            }
        }
        updateUI();

        // Make window visible and fix divider
        setVisible(true);
        SwingUtilities.invokeLater(() -> lR.setDividerLocation(0.75));
        addComponentListener(new ComponentAdapter() {
            public void componentResized(ComponentEvent evt) {
                lR.setDividerLocation(0.75);
            }
        });
    }

    private void playBackgroundMusic(URL soundURL) {//method to play the loaded music
        try {
            AudioInputStream audioStream = AudioSystem.getAudioInputStream(soundURL);
            clip = AudioSystem.getClip();
            clip.open(audioStream);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();
        } catch (Exception e) {
            System.out.println("error getting music");;
        }
    }

    // HELPER METHODS //

    private void handleClick(int guiRow, int guiCol) {//handle clicks of the button board
        if (playType == 1 && !currentTurn.equals(playerColor)) {
            JOptionPane.showMessageDialog(this, "Not your turn!");
            return;
        }

        int row = flipped ? 7 - guiRow : guiRow;
        int col = flipped ? 7 - guiCol : guiCol;
        Piece clicked = b.getBoard()[row][col];

        if (selectedRow == -1 && clicked != null && clicked.getColor().equals(currentTurn)) {//first click processing
            resetHighlights();
            selectedRow = row;
            selectedCol = col;
            int btnRow = flipped ? 7 - selectedRow : selectedRow;
            int btnCol = flipped ? 7 - selectedCol : selectedCol;
            clickBoard[btnRow][btnCol].setBackground(Color.YELLOW);
            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 8; j++) {
                    int cRow = flipped ? 7 - i : i;
                    int cCol = flipped ? 7 - j : j;
                    if (tryMove(selectedRow, selectedCol, i, j, false, currentTurn, false)) {
                        if ((cRow + cCol) % 2 == 0) {
                            clickBoard[cRow][cCol].setBackground(lYellow);
                        } else {
                            clickBoard[cRow][cCol].setBackground(dYellow);
                        }
                    }
                }
            }
        } else if (selectedRow != -1) {
            // Validate that selectedRow and selectedCol point to a valid piece
            if (b.getBoard()[selectedRow][selectedCol] == null) {
                resetHighlights();
                selectedRow = -1;
                selectedCol = -1;
                return;
            }
            if (playType == 1) {
                // Send move to server
                String move = transcribeMove(b.getBoard()[selectedRow][selectedCol].getType(),
                        selectedRow, selectedCol, row, col,
                        b.getBoard()[row][col] != null ||
                                (b.getBoard()[selectedRow][selectedCol].getType().equals("Pawn") &&
                                        col != selectedCol && row == enPassantTargetRow && col == enPassantTargetCol));
                if (b.getBoard()[selectedRow][selectedCol].getType().equals("Pawn") &&
                        ((currentTurn.equals("White") && row == 0) || (currentTurn.equals("Black") && row == 7))) {
                    String[] choices = {"Queen", "Rook", "Bishop", "Knight"};
                    String choice = (String) JOptionPane.showInputDialog(this, "Promote to:", "Promotion",
                            JOptionPane.PLAIN_MESSAGE, null, choices, "Queen");
                    if (choice != null) {
                        move += "=" + (choice.equals("Knight") ? "N" : choice.charAt(0));
                    }
                }
                out.println("MOVE " + move);
            } else {
                if (tryMove(selectedRow, selectedCol, row, col, true, currentTurn, false)) {
                    currentTurn = currentTurn.equals("White") ? "Black" : "White";
                    if (playType == 0) {
                        flipped = !flipped;
                    }
                    if (playType == 0 || playType == 2 || playType == 3) {
                        //write the game moves to a file
                        try {
                            FileWriter fr = new FileWriter("history.txt");
                            PrintWriter pw = new PrintWriter(fr);
                            for (String s : whiteMoves) {
                                pw.print(s + ", ");
                            }
                            pw.print("\n");
                            for (String s : blackMoves) {
                                pw.print(s + ", ");
                            }
                            pw.close();
                            fr.close();
                        } catch (Exception e) {
                            System.out.println("Error in file writing");
                        }
                    }
                    updateUI();
                    checkGameEnd();
                }
                resetHighlights();
                selectedRow = -1;
                selectedCol = -1;
            }
        }
    }

    private ArrayList<int[]> generateLegalMoves(String color) {//return all the legal moves for a color in a position
        ArrayList<int[]> legalMoves = new ArrayList<>();
        for (int fromRow = 0; fromRow < 8; fromRow++) {
            for (int fromCol = 0; fromCol < 8; fromCol++) {
                Piece piece = b.getBoard()[fromRow][fromCol];
                if (piece != null && piece.getColor().equals(color)) {
                    for (int toRow = 0; toRow < 8; toRow++) {
                        for (int toCol = 0; toCol < 8; toCol++) {
                            if (tryMove(fromRow, fromCol, toRow, toCol, false, color, false)) {
                                if (piece.getType().equals("Pawn") &&
                                        ((color.equals("White") && toRow == 0) || (color.equals("Black") && toRow == 7))) {
                                    legalMoves.add(new int[]{fromRow, fromCol, toRow, toCol, 0}); // Knight
                                    legalMoves.add(new int[]{fromRow, fromCol, toRow, toCol, 1}); // Bishop
                                    legalMoves.add(new int[]{fromRow, fromCol, toRow, toCol, 2}); // Rook
                                    legalMoves.add(new int[]{fromRow, fromCol, toRow, toCol, 3}); // Queen
                                } else {
                                    legalMoves.add(new int[]{fromRow, fromCol, toRow, toCol, -1});
                                }
                            }
                        }
                    }
                }
            }
        }
        return legalMoves;
    }

    private double evaluateBoard() {//assigns a decimal score to a position
        int score = 0;
        //table for calculating pawn, knight and bishop moves
        final int[][] pawnTable = {
                {0, 0, 0, 0, 0, 0, 0, 0},
                {50, 50, 50, 50, 50, 50, 50, 50},
                {10, 10, 20, 30, 30, 20, 10, 10},
                {5, 5, 10, 25, 25, 10, 5, 5},
                {0, 0, 0, 20, 20, 0, 0, 0},
                {5, -5, -10, 0, 0, -10, -5, 5},
                {5, 10, 10, -20, -20, 10, 10, 5},
                {0, 0, 0, 0, 0, 0, 0, 0}
        };
        final int[][] knightTable = {
                {-50, -40, -30, -30, -30, -30, -40, -50},
                {-40, -20, 0, 0, 0, 0, -20, -40},
                {-30, 0, 10, 15, 15, 10, 0, -30},
                {-30, 5, 15, 20, 20, 15, 5, -30},
                {-30, 0, 15, 20, 20, 15, 0, -30},
                {-30, 5, 10, 15, 15, 10, 5, -30},
                {-40, -20, 0, 5, 5, 0, -20, -40},
                {-50, -40, -30, -30, -30, -30, -40, -50}
        };

        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = b.getBoard()[row][col];
                if (piece != null) {
                    int value = 0;
                    int tableValue = 0;
                    switch (piece.getType()) {
                        case "Pawn":
                            value = piece.getValue();
                            tableValue = pawnTable[row][col];
                            break;
                        case "Knight", "Bishop":
                            value = piece.getValue();
                            tableValue = knightTable[row][col];
                            break;
                        case "Rook", "Queen":
                            value = piece.getValue();
                            break;
                        case "King":
                            break;
                    }
                    if (piece.getColor().equals("White")) {
                        score += value + tableValue;
                    } else {
                        score -= (value) + (piece.getType().equals("Pawn") || piece.getType().equals("Knight") ?
                                pawnTable[7 - row][col] : tableValue);
                    }
                }
            }
        }
        return score;
    }

    private int[] findBestMove(String color, int depth) {//finds best move in a position
        ArrayList<int[]> legalMoves = generateLegalMoves(color);
        if (legalMoves.isEmpty()) return null;

        int[] bestMove = null;
        double bestValue = color.equals("White") ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
        double alpha = Double.NEGATIVE_INFINITY;
        double beta = Double.POSITIVE_INFINITY;

        for (int[] move : legalMoves) {
            Piece[][] backup = copyBoard();
            boolean valid = tryMove(move[0], move[1], move[2], move[3], true, color, true);
            if (valid) {
                if (move[4] != -1) {//handle promotions
                    String promotionType = switch (move[4]) {
                        case 0 -> "Knight";
                        case 1 -> "Bishop";
                        case 2 -> "Rook";
                        default -> "Queen";
                    };
                    b.getBoard()[move[2]][move[3]] = new Piece(promotionType, color);
                }
                double value = alphaBeta(depth - 1, alpha, beta, color.equals("White") ? "Black" : "White");
                restoreBoard(backup);

                if (color.equals("White")) {
                    if (value > bestValue) {
                        bestValue = value;
                        bestMove = move;
                        alpha = Math.max(alpha, bestValue);
                    }
                } else {
                    if (value < bestValue) {
                        bestValue = value;
                        bestMove = move;
                        beta = Math.min(beta, bestValue);
                    }
                }
                if (beta <= alpha) break;//prune
            }
        }
        return bestMove;
    }

    private double alphaBeta(int depth, double alpha, double beta, String color) {
        if (depth == 0 || checkEnd()) {
            return evaluateBoard();
        }

        ArrayList<int[]> legalMoves = generateLegalMoves(color);
        if (legalMoves.isEmpty()) {
            return evaluateBoard();
        }

        if (color.equals("White")) {
            double maxEval = Double.NEGATIVE_INFINITY;
            for (int[] move : legalMoves) {//go through all the moves and sees which one gives the best result
                Piece[][] backup = copyBoard();
                boolean valid = tryMove(move[0], move[1], move[2], move[3], true, color, true);
                if (valid) {
                    if (move[4] != -1) {
                        String promotionType = switch (move[4]) {
                            case 0 -> "Knight";
                            case 1 -> "Bishop";
                            case 2 -> "Rook";
                            default -> "Queen";
                        };
                        b.getBoard()[move[2]][move[3]] = new Piece(promotionType, color);
                    }
                    double eval = alphaBeta(depth - 1, alpha, beta, "Black");
                    restoreBoard(backup);
                    maxEval = Math.max(maxEval, eval);
                    alpha = Math.max(alpha, maxEval);
                    if (beta <= alpha) break;//prunes branches that give an advantage to an opponent
                }
            }
            return maxEval;
        } else {//same logic except colours are flipped
            double minEval = Double.POSITIVE_INFINITY;
            for (int[] move : legalMoves) {
                Piece[][] backup = copyBoard();
                boolean valid = tryMove(move[0], move[1], move[2], move[3], true, color, true);
                if (valid) {
                    if (move[4] != -1) {
                        String promotionType = switch (move[4]) {
                            case 0 -> "Knight";
                            case 1 -> "Bishop";
                            case 2 -> "Rook";
                            default -> "Queen";
                        };
                        b.getBoard()[move[2]][move[3]] = new Piece(promotionType, color);
                    }
                    double eval = alphaBeta(depth - 1, alpha, beta, "White");
                    restoreBoard(backup);
                    minEval = Math.min(minEval, eval);
                    beta = Math.min(beta, minEval);
                    if (beta <= alpha) break;
                }
            }
            return minEval;
        }
    }

    private void listenToServer() {
        //reads the in from the buffered reader from the server
        try {
            String message;
            while ((message = in.readLine()) != null) {
                String[] parts = message.split(" ", 2);
                String command = parts[0];
                String data = parts.length > 1 ? parts[1] : "";

                SwingUtilities.invokeLater(() -> {
                    switch (command) {
                        case "COLOR"://gives the people white and black
                            playerColor = data;
                            name.setText(playerColor + " Player");
                            flipped = playerColor.equals("Black");
                            updateUI();
                            break;
                        case "START"://starts the game
                            JOptionPane.showMessageDialog(this, "Game started! " + playerColor + " is your color.");
                            break;
                        case "VALID"://valid move
                            doMove(getMove(data));
                            break;
                        case "INVALID"://invalid move (pop-up)
                            JOptionPane.showMessageDialog(this, "Invalid move: " + data);
                            resetHighlights();
                            selectedRow = -1;
                            selectedCol = -1;
                            updateUI();
                            break;
                        case "DRAW_OFFER"://draw offer (pop-up)
                            int result = JOptionPane.showConfirmDialog(this, data + " offers a draw!", "Draw Offer", JOptionPane.YES_NO_OPTION);
                            if (result == JOptionPane.YES_OPTION) {
                                out.println("DRAW_ACCEPT");
                            }
                            break;
                        case "GAME_END"://end the game
                            JOptionPane.showMessageDialog(this, "Game Over: " + data);
                            currentTurn = "done";
                            updateUI();
                            resign.removeActionListener(this);
                            offerDraw.setText("New Game");
                            try {
                                socket.close();
                            } catch (Exception e) {
                                System.out.println("server connection error");;
                            }
                            break;
                    }
                });
            }
        } catch (Exception e) {//catch any errors
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(this, "Disconnected from server");
                dispose();
            });
        }
    }

    boolean tryMove(int fromRow, int fromCol, int toRow, int toCol, boolean realMove, String color, boolean eng) {
        Piece selected = b.getBoard()[fromRow][fromCol];
        if (selected == null || !selected.getColor().equals(color)) return false;

        Piece target = b.getBoard()[toRow][toCol];
        if (target != null && target.getColor().equals(selected.getColor())) return false;

        int dRow = toRow - fromRow;
        int dCol = toCol - fromCol;

        if (selected.getType().equals("King")) {
            int[] oppKingPos = findKingPosition(color.equals("White") ? "Black" : "White");
            if (oppKingPos[0] != -1 && oppKingPos[1] != -1) {
                int oppKingRow = oppKingPos[0];
                int oppKingCol = oppKingPos[1];
                if (Math.abs(toRow - oppKingRow) <= 1 && Math.abs(toCol - oppKingCol) <= 1) {
                    return false; // Kings cannot be adjacent
                }
            }
        }

        boolean validMoveFound = false;
        boolean isCapture = target != null;
        String moveNotation = null;

        // Handle castling
        if (selected.getType().equals("King") && dRow == 0 && Math.abs(dCol) == 2) {
            if (selected.hasMoved()) return false;

            boolean isWhite = selected.getColor().equals("White");
            if ((isWhite && fromRow != 7) || (!isWhite && fromRow != 0) || fromCol != 4) return false;

            int rookCol = (dCol > 0) ? 7 : 0;
            int direction = (dCol > 0) ? 1 : -1;
            Piece rook = b.getBoard()[fromRow][rookCol];

            if (rook == null || !rook.getType().equals("Rook") || rook.hasMoved()) return false;

            int startCol = fromCol + direction;
            int endCol = rookCol;
            if (dCol < 0) {
                startCol = fromCol - 1;
                endCol = rookCol; // Check b8 (col 1) by setting endCol to 0 (a8)
            }
            for (int col = startCol; col != endCol; col += direction) {
                if (b.getBoard()[fromRow][col] != null) return false;
            }

            int[] checkCols = (dCol > 0) ? new int[]{fromCol + 1, fromCol + 2} : new int[]{fromCol - 1, fromCol - 2}; // d8, c8 for queenside
            for (int col : checkCols) {
                Piece[][] backup = copyBoard();
                movePiece(fromRow, fromCol, fromRow, col);
                boolean check = isKingInCheck(color);
                restoreBoard(backup);
                if (check) return false;
            }

            if (isKingInCheck(color)) return false;

            if (realMove) {
                b.getBoard()[toRow][toCol] = selected;
                b.getBoard()[fromRow][fromCol] = null;
                selected.setHasMoved(true);

                int newRookCol = (dCol > 0) ? toCol - 1 : toCol + 1;
                b.getBoard()[fromRow][newRookCol] = rook;
                b.getBoard()[fromRow][rookCol] = null;
                rook.setHasMoved(true);
                moveNotation = dCol > 0 ? "O-O" : "O-O-O";
            }
            validMoveFound = true;
        } else {
            // Check piece-specific moves
            outerLoop:
            for (int[] move : selected.getMoves()) {
                for (int scale = 1; scale <= selected.getScaleMoves(); scale++) {
                    int r = move[0] * scale;
                    int c = move[1] * scale;

                    if (dRow == r && dCol == c) {
                        if (selected.getType().equals("Pawn")) {
                            int splMove = selected.getColor().equals("White") ? -1 : 1;
                            if (dCol == 0 && dRow == splMove && target == null) {
                                validMoveFound = true;
                                break outerLoop;
                            }
                            if (Math.abs(dCol) == 1 && dRow == splMove && target != null &&
                                    !target.getColor().equals(selected.getColor())) {
                                isCapture = true;
                                validMoveFound = true;
                                break outerLoop;
                            }
                            if (dCol == 0 && dRow == 2 * splMove && target == null &&
                                    b.getBoard()[fromRow + splMove][fromCol] == null &&
                                    ((fromRow == 6 && splMove == -1) || (fromRow == 1 && splMove == 1))) {
                                validMoveFound = true;
                                if (realMove) {
                                    enPassantPossible = true;
                                    enPassantTargetRow = fromRow + splMove;
                                    enPassantTargetCol = fromCol;
                                }
                                break outerLoop;
                            }
                            if (dCol != 0 && dRow == splMove && target == null && enPassantPossible &&
                                    toRow == enPassantTargetRow && toCol == enPassantTargetCol) {
                                Piece enPassantPawn = b.getBoard()[toRow - splMove][toCol];
                                if (enPassantPawn != null && enPassantPawn.getType().equals("Pawn") &&
                                        !enPassantPawn.getColor().equals(selected.getColor())) {
                                    isCapture = true;
                                    validMoveFound = true;
                                    if (realMove) {
                                        b.getBoard()[toRow - splMove][toCol] = null;
                                    }
                                }
                                break outerLoop;
                            }
                            return false;
                        }

                        if (!selected.getType().equals("Knight") && selected.getScaleMoves() > 1) {
                            int stepRow = Integer.signum(dRow);
                            int stepCol = Integer.signum(dCol);
                            int currRow = fromRow + stepRow;
                            int currCol = fromCol + stepCol;
                            while (currRow != toRow || currCol != toCol) {
                                if (b.getBoard()[currRow][currCol] != null) return false;
                                currRow += stepRow;
                                currCol += stepCol;
                            }
                        }

                        validMoveFound = true;
                        break outerLoop;
                    }
                }
            }
        }

        if (!validMoveFound) return false;

        // Check if move puts own king in check
        Piece[][] backup = copyBoard();
        movePiece(fromRow, fromCol, toRow, toCol);

        if (isKingInCheck(color)) {
            restoreBoard(backup);
            return false;
        }

        if (realMove) {
            // Handle pawn promotion
            String promotionType = null;
            if (selected.getType().equals("Pawn") &&
                    ((color.equals("White") && toRow == 0) || (color.equals("Black") && toRow == 7))) {
                String[] choices = {"Queen", "Rook", "Bishop", "Knight"};
                promotionType = (playType == 2 && !color.equals(playerColor)) ? "Queen" :
                        (String) JOptionPane.showInputDialog(this, "Promote to:", "Promotion",
                                JOptionPane.PLAIN_MESSAGE, null, choices, "Queen");
                if (promotionType != null) {
                    b.getBoard()[toRow][toCol] = new Piece(promotionType, color);
                }
            }

            // Generate move notation
            if (moveNotation == null) {
                moveNotation = transcribeMove(selected.getType(), fromRow, fromCol, toRow, toCol, isCapture);
                if (promotionType != null) {
                    moveNotation += "=" + (promotionType.equals("Knight") ? "N" : promotionType.charAt(0));
                }
            }

            // Add to move list
            if (!eng) {
                if (color.equals("White")) {
                    addWhiteMove(moveNotation);
                } else {
                    addBlackMove(moveNotation);
                }
            }

            // Reset en passant if not a double pawn move
            if (!selected.getType().equals("Pawn") || Math.abs(dRow) != 2) {
                enPassantPossible = false;
                enPassantTargetRow = -1;
                enPassantTargetCol = -1;
            }
        } else {
            restoreBoard(backup);
        }

        return true;
    }

    private String transcribeMove(String type, int fromRow, int fromCol, int toRow, int toCol, boolean capture) {
        String move = "";
        Piece[][] backup = copyBoard();
        movePiece(fromRow, fromCol, toRow, toCol); // Apply move to check opponent’s state
        String opponentColor = currentTurn.equals("White") ? "Black" : "White";

        if (type.equals("Pawn")) {
            if (capture) {
                boolean needsRank = false;
                for (int i = 0; i < 8; i++) {
                    if (i == fromRow) continue;
                    Piece p = b.getBoard()[i][fromCol];
                    if (p != null && p.getType().equals("Pawn") && p.getColor().equals(currentTurn)) {
                        int dir = currentTurn.equals("White") ? -1 : 1;
                        if (i + dir == toRow && Math.abs(fromCol - toCol) == 1) {
                            needsRank = true;
                            break;
                        }
                    }
                }
                move += numToFile(fromCol);
                if (needsRank) {
                    move += (8 - fromRow);
                }
                move += "x";
                if (toRow == enPassantTargetRow && toCol == enPassantTargetCol) {
                    move += numToFile(toCol) + (8 - toRow);
                } else {
                    move += numToFile(toCol) + (8 - toRow);
                }
            } else {
                move += numToFile(toCol) + (8 - toRow);
            }
        } else {
            switch (type) {
                case "Knight" -> move += "N";
                case "Bishop" -> move += "B";
                case "Rook" -> move += "R";
                case "Queen" -> move += "Q";
                case "King" -> move += "K";
            }

            if (!type.equals("King")) {
                boolean fileDisamb = needsFileDisambiguation(type, fromRow, fromCol, toRow, toCol);
                boolean rankDisamb = needsRankDisambiguation(type, fromRow, fromCol, toRow, toCol);
                if (fileDisamb) {
                    move += numToFile(fromCol);
                } else if (rankDisamb) {
                    move += (8 - fromRow);
                }
            }
            if (capture) {
                move += "x";
            }
            move += numToFile(toCol) + (8 - toRow);
        }

        // Check opponent’s state
        if (isCheckmate(opponentColor, b)) {
            move += "#";
        } else if (isKingInCheck(opponentColor)) {
            move += "+";
        } else if (checkEnd() && !isKingInCheck(opponentColor)) { // Stalemate check
            // Don’t add suffix to move, but ensure game result is handled in checkGameEnd
        }

        restoreBoard(backup); // Restore board
        return move;
    }

    private int[] findKingPosition(String color) {
        //method returns array of the x and y pos of king of color
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = b.getBoard()[i][j];
                if (p != null && p.getType().equals("King") && p.getColor().equals(color)) {
                    return new int[]{i, j};
                }
            }
        }
        return new int[]{-1, -1};
    }

    private void movePiece(int fromRow, int fromCol, int toRow, int toCol) {
        //no legality check, just moves the piece
        Piece selected = b.getBoard()[fromRow][fromCol];
        if (selected == null) return;
        selected.setHasMoved(true);
        b.getBoard()[toRow][toCol] = selected;
        b.getBoard()[fromRow][fromCol] = null;
    }

    private Piece[][] copyBoard() {
        //method to return a copy of the board
        Piece[][] copy = new Piece[8][8];
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = b.getBoard()[i][j];
                copy[i][j] = (p != null) ? p.copy() : null;
            }
        }
        return copy;
    }

    private boolean isKingInCheck(String color) {
        //finds the king of color
        int[] kingPos = findKingPosition(color);
        int kRow = kingPos[0];
        int kCol = kingPos[1];
        if (kRow == -1 || kCol == -1) return false;
        //checks if the king is in check
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = b.getBoard()[i][j];
                if (p != null && !p.getColor().equals(color) && !p.getType().equals("King")) {
                    if (canPieceAttack(i, j, kRow, kCol)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean canPieceAttack(int fromRow, int fromCol, int toRow, int toCol) {
        //same logic as try move but no extra conditions of king being in check or if move is by color
        Piece p = b.getBoard()[fromRow][fromCol];
        if (p == null) return false;
        if (b.getBoard()[toRow][toCol] != null && b.getBoard()[toRow][toCol].getType().equals("King") && p.getType().equals("King")) {
            return false;
        }

        int dRow = toRow - fromRow;
        int dCol = toCol - fromCol;

        for (int[] move : p.getMoves()) {
            for (int scale = 1; scale <= p.getScaleMoves(); scale++) {
                int r = move[0] * scale;
                int c = move[1] * scale;

                if (r == dRow && c == dCol) {
                    if (p.getType().equals("Pawn")) {
                        int dir = p.getColor().equals("White") ? -1 : 1;
                        if (dRow == dir && Math.abs(dCol) == 1) {
                            Piece target = b.getBoard()[toRow][toCol];
                            return target != null && !target.getColor().equals(p.getColor());
                        }
                        return false;
                    }

                    if (!p.getType().equals("Knight") && p.getScaleMoves() > 1) {
                        int stepRow = Integer.signum(dRow);
                        int stepCol = Integer.signum(dCol);
                        int currRow = fromRow + stepRow;
                        int currCol = fromCol + stepCol;
                        while (currRow != toRow || currCol != toCol) {
                            if (b.getBoard()[currRow][currCol] != null) return false;
                            currRow += stepRow;
                            currCol += stepCol;
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    void checkGameEnd() {
        String color = currentTurn;
        boolean hasMoves = false;
        outer:
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = b.getBoard()[i][j];
                if (p != null && p.getColor().equals(color)) {
                    for (int x = 0; x < 8; x++) {
                        for (int y = 0; y < 8; y++) {
                            if (tryMove(i, j, x, y, false, color, false)) {
                                hasMoves = true;
                                break outer;
                            }
                        }
                    }
                }
            }
        }
        if (!hasMoves) {
            if (isKingInCheck(color)) {
                JOptionPane.showMessageDialog(this, color + " is checkmated!");
                currentTurn = "done";
                updateUI();
                resign.removeActionListener(this);
                offerDraw.setText("New Game");
            } else {
                JOptionPane.showMessageDialog(this, "Stalemate!");
                addWhiteMove("1/2-1/2");
                addBlackMove("1/2-1/2");
                writeMoves();
                currentTurn = "done";
                updateUI();
                resign.removeActionListener(this);
                offerDraw.setText("New Game");
            }
        }
    }

    boolean checkEnd() {
        String color = currentTurn;
        boolean hasMoves = false;
        //checks if any piece on the board can move
        outer:
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = b.getBoard()[i][j];
                if (p != null && p.getColor().equals(color)) {
                    for (int x = 0; x < 8; x++) {
                        for (int y = 0; y < 8; y++) {
                            if (tryMove(i, j, x, y, false, color, false)) {
                                hasMoves = true;
                                break outer;
                            }
                        }
                    }
                }
            }
        }
        return !hasMoves;
    }

    boolean isCheckmate(String color, Board r) {
        //checks is king is in check and cant get out of this check
        if (!isKingInCheck(color)) return false;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = r.getBoard()[i][j];
                if (p != null && p.getColor().equals(color)) {
                    for (int x = 0; x < 8; x++) {
                        for (int y = 0; y < 8; y++) {
                            if (tryMove(i, j, x, y, false, color, false)) {
                                return false;
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    private void restoreBoard(Piece[][] saved) {
        for (int i = 0; i < 8; i++) {
            System.arraycopy(saved[i], 0, b.getBoard()[i], 0, 8);
        }
    }

    private void updateUI() {
        board.removeAll();
        right.removeAll();

        // Update board
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                int row = flipped ? 7 - i : i;
                int col = flipped ? 7 - j : j;
                JButton btn = clickBoard[i][j];
                Piece p = b.getBoard()[row][col];
                btn.setIcon(p != null ? p.getPieceIcon() : null);

                if ((row + col) % 2 == 0) {
                    btn.setBackground(new Color(240, 217, 181));
                } else {
                    btn.setBackground(new Color(181, 136, 99));
                }
                board.add(btn);
            }
        }

        // Update right panel
        if (!flipped) {
            g.fill = GridBagConstraints.BOTH;
            g.gridx = 0;
            g.gridy = 0;
            g.gridwidth = 2;
            right.add(oppName, g);
            g.gridy = 3;
            right.add(name, g);
        } else {
            g.fill = GridBagConstraints.BOTH;
            g.gridx = 0;
            g.gridy = 3;
            g.gridwidth = 2;
            right.add(oppName, g);
            g.gridy = 0;
            right.add(name, g);
        }

        // Update move table
        model.setRowCount(0);
        int maxMoves = Math.max(whiteMoves.length, blackMoves.length);
        for (int k = 0; k < maxMoves; k++) {
            String whiteMove = k < whiteMoves.length ? whiteMoves[k] : "";
            String blackMove = k < blackMoves.length ? blackMoves[k] : "";
            model.addRow(new String[]{whiteMove, blackMove});
        }

        // Re-add table and buttons
        g.fill = GridBagConstraints.BOTH;
        g.gridx = 0;
        g.gridy = 1;
        g.gridwidth = 2;
        g.gridheight = 1;
        g.weightx = 1.0;
        g.weighty = 1.0;
        right.add(movesScroll, g);
        g.fill = GridBagConstraints.NONE;
        g.weightx = 0;
        g.weighty = 0;
        g.gridx = 0;
        g.gridy = 4;
        right.add(resign, g);
        g.gridy = 5;
        right.add(offerDraw, g);
        g.gridy = 6;
        right.add(music, g);
        if (playType == 2) {
            g.gridy = 7;
            right.add(engineMove, g);
        }

        board.revalidate();
        board.repaint();
        right.revalidate();
        right.repaint();
    }

    private void resetHighlights() {
        //reset board colours and colors king square red if in check
        int[] kingPos = findKingPosition(currentTurn);
        boolean kingInCheck = isKingInCheck(currentTurn);

        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                int row = flipped ? 7 - i : i;
                int col = flipped ? 7 - j : j;
                JButton btn = clickBoard[i][j];
                if ((row + col) % 2 == 0) {
                    btn.setBackground(new Color(240, 217, 181));
                } else {
                    btn.setBackground(new Color(181, 136, 99));
                }
                if (kingInCheck && kingPos[0] != -1 && kingPos[1] != -1) {
                    int guiKingRow = flipped ? 7 - kingPos[0] : kingPos[0];
                    int guiKingCol = flipped ? 7 - kingPos[1] : kingPos[1];
                    if (i == guiKingRow && j == guiKingCol) {
                        btn.setBackground(Color.RED);
                    }
                }
            }
        }
    }

    //iterates through board to find if any other piece of same type on same rank
    private boolean needsFileDisambiguation(String type, int fromRow, int fromCol, int toRow, int toCol) {
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                if (i == fromRow && j == fromCol) continue;
                Piece p = b.getBoard()[i][j];
                if (p != null && p.getType().equals(type) && p.getColor().equals(currentTurn) && j != fromCol) {
                    if (canPieceAttack(i, j, toRow, toCol)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    //same logic but for same file as function above
    private boolean needsRankDisambiguation(String type, int fromRow, int fromCol, int toRow, int toCol) {
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                if (i == fromRow && j == fromCol) continue;
                Piece p = b.getBoard()[i][j];
                if (p != null && p.getType().equals(type) && p.getColor().equals(currentTurn) && i != fromRow) {
                    if (canPieceAttack(i, j, toRow, toCol)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    //method to extract move coords from an algebraic notation move
    int[] getMove(String move) {
        try {
            int promotion = -1;
            if (move == null || move.trim().isEmpty()) {
                return null;
            }

            move = move.trim();
            String originalMove = move;
            move = move.replaceAll("x", "");
            move = move.replaceAll("\\+", "");
            move = move.replaceAll("#", "");
            move = move.replaceAll("1/2-1/2", "");
            move = move.trim();

            if (move.equals("O-O") || move.equals("O-O-O")) {//handle castling
                int fromRow = currentTurn.equals("White") ? 7 : 0;
                int fromCol = 4;
                int toCol = move.equals("O-O") ? 6 : 2;
                return new int[]{fromRow, fromCol, fromRow, toCol, -1};
            }

            // Handle promotion
            if (move.contains("=")) {
                int eqIndex = move.indexOf("=");
                String p = move.substring(eqIndex + 1);
                move = move.substring(0, eqIndex);
                switch (p) {
                    case "N" -> promotion = 0;
                    case "B" -> promotion = 1;
                    case "R" -> promotion = 2;
                    case "Q" -> promotion = 3;
                    default -> {
                        return null;
                    }
                }
            }

            // Determine piece type
            String type;
            int startIndex = 0;
            if (!move.isEmpty() && "NBRQK".indexOf(move.charAt(0)) != -1) {
                switch (move.charAt(0)) {
                    case 'N':
                        type = "Knight";
                        break;
                    case 'B':
                        type = "Bishop";
                        break;
                    case 'R':
                        type = "Rook";
                        break;
                    case 'Q':
                        type = "Queen";
                        break;
                    case 'K':
                        type = "King";
                        break;
                    default:
                        return null;
                }
                startIndex = 1;
            } else {
                type = "Pawn";
            }

            //get to square
            int mLength = 2;
            if (move.length() < mLength) return null;
            String dest = move.substring(move.length() - mLength);
            int toCol = fileToNum(dest.substring(0, 1));
            int toRow = -1;
            try {
                toRow = 8 - Integer.parseInt(dest.substring(1, 2));
            } catch (Exception _) {
            }
            if (toCol < 0 || toRow < 0 || toRow > 7 || toCol > 7) {
                return null;
            }

            //handle disambiguation
            String disamb = move.substring(startIndex, move.length() - mLength);
            int fromRow = -1;
            int fromCol = -1;

            if (type.equals("Pawn")) {
                fromCol = disamb.length() == 1 ? fileToNum(disamb) : fileToNum(move.substring(0, 1));
                if (fromCol < 0) return null;
                int dir = currentTurn.equals("White") ? -1 : 1;
                if (b.getBoard()[toRow - dir][fromCol] != null &&
                        b.getBoard()[toRow - dir][fromCol].getType().equals("Pawn") &&
                        b.getBoard()[toRow - dir][fromCol].getColor().equals(currentTurn)) {
                    fromRow = toRow - dir;
                } else if (b.getBoard()[toRow - 2 * dir][fromCol] != null &&
                        b.getBoard()[toRow - 2 * dir][fromCol].getType().equals("Pawn") &&
                        b.getBoard()[toRow - 2 * dir][fromCol].getColor().equals(currentTurn) &&
                        ((currentTurn.equals("White") && toRow - 2 * dir == 6) ||
                                (currentTurn.equals("Black") && toRow - 2 * dir == 1))) {
                    fromRow = toRow - 2 * dir;
                } else if (disamb.length() == 2 && disamb.matches("[a-h][1-8]")) {
                    fromCol = fileToNum(disamb.substring(0, 1));
                    try {
                        fromRow = 8 - Integer.parseInt(disamb.substring(1, 2));
                    } catch (Exception _) {
                    }
                }
            } else {
                if (disamb.isEmpty()) {
                    outerloop:
                    for (int i = 0; i < 8; i++) {
                        for (int j = 0; j < 8; j++) {
                            Piece p = b.getBoard()[i][j];
                            if (p != null && p.getType().equals(type) && p.getColor().equals(currentTurn)) {
                                if (tryMove(i, j, toRow, toCol, false, currentTurn, false)) {
                                    fromRow = i;
                                    fromCol = j;
                                    break outerloop;
                                }
                            }
                        }
                    }
                } else if (disamb.length() == 1) {
                    if (disamb.matches("[a-h]")) {
                        fromCol = fileToNum(disamb);
                        for (int i = 0; i < 8; i++) {
                            Piece p = b.getBoard()[i][fromCol];
                            if (p != null && p.getType().equals(type) && p.getColor().equals(currentTurn)) {
                                if (tryMove(i, fromCol, toRow, toCol, false, currentTurn, false)) {
                                    fromRow = i;
                                    break;
                                }
                            }
                        }
                    } else if (disamb.matches("[1-8]")) {
                        try {
                            fromRow = 8 - Integer.parseInt(disamb);
                        } catch (Exception _) {
                        }
                        for (int j = 0; j < 8; j++) {
                            Piece p = b.getBoard()[fromRow][j];
                            if (p != null && p.getType().equals(type) && p.getColor().equals(currentTurn)) {
                                if (tryMove(fromRow, j, toRow, toCol, false, currentTurn, false)) {
                                    fromCol = j;
                                    break;
                                }
                            }
                        }
                    }
                } else if (disamb.length() == 2) {
                    fromCol = fileToNum(disamb.substring(0, 1));
                    try {
                        fromRow = 8 - Integer.parseInt(disamb.substring(1, 2));
                    } catch (Exception _) {
                    }
                    Piece p = b.getBoard()[fromRow][fromCol];
                    if (p == null || !p.getType().equals(type) || !p.getColor().equals(currentTurn)) {
                        return null;
                    }
                }
            }

            if (fromRow == -1 || fromCol == -1) {
                return null;
            }
            return new int[]{fromRow, fromCol, toRow, toCol, promotion};
        } catch (Exception e) {
            return null;
        }
    }

    void doMove(int[] move) {
        Piece[][] backup = copyBoard();
        //checks legality and does the move
        if (tryMove(move[0], move[1], move[2], move[3], true, currentTurn, false)) {
            if (move[4] != -1 && b.getBoard()[move[2]][move[3]].getType().equals("Pawn")) {
                String p;
                switch (move[4]) {
                    case 1 -> p = "Bishop";
                    case 2 -> p = "Rook";
                    case 3 -> p = "Queen";
                    default -> p = "Knight";
                }
                b.getBoard()[move[2]][move[3]] = new Piece(p, currentTurn);
            }
            currentTurn = currentTurn.equals("White") ? "Black" : "White";
            if (playType == 0) {
                flipped = !flipped;
            }
            updateUI();
            checkGameEnd();
        } else {
            restoreBoard(backup);
        }
    }

    private String numToFile(int m) {//method to convert the number to corresponding file letter
        return switch (m) {
            case 0 -> "a";
            case 1 -> "b";
            case 2 -> "c";
            case 3 -> "d";
            case 4 -> "e";
            case 5 -> "f";
            case 6 -> "g";
            case 7 -> "h";
            default -> "";
        };
    }

    private int fileToNum(String m) {//method to convert the file letter to corresponding number
        return switch (m) {
            case "a" -> 0;
            case "b" -> 1;
            case "c" -> 2;
            case "d" -> 3;
            case "e" -> 4;
            case "f" -> 5;
            case "g" -> 6;
            case "h" -> 7;
            default -> -1;
        };
    }

    private void writeMoves() {
        try {
            FileWriter fr = new FileWriter("history.txt", false);
            PrintWriter pr = new PrintWriter(fr);
            pr.println(Arrays.toString(whiteMoves).replace("[", "").replace("]", ""));
            pr.println(Arrays.toString(blackMoves).replace("[", "").replace("]", ""));
            pr.close();
        } catch (Exception e) {
            System.out.println("error writing file");
        }
    }

    //process button clicks on right gui
    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == resign) {//give win to opponent
            if (!offerDraw.getText().equals("New Game")) {
                if (playType == 1) {
                    out.println("RESIGN");
                } else {
                    if (currentTurn.equals("White")) {
                        addBlackMove("1/0");
                        addWhiteMove("0/1");
                    } else {
                        addWhiteMove("1/0");
                        addBlackMove("0/1");
                    }
                    writeMoves();
                    JOptionPane.showMessageDialog(this, currentTurn + " resigns!");
                    currentTurn = "done";
                    updateUI();
                    resign.removeActionListener(this);
                    offerDraw.setText("New Game");
                }
            }
        } else if (e.getSource() == offerDraw) {//dual purpose button to either start a new game or offer a draw
            if (!offerDraw.getText().equals("New Game")) {
                if (playType == 1) {
                    out.println("DRAW_OFFER");
                } else {
                    int draw = JOptionPane.showConfirmDialog(this, currentTurn + " offers a draw!",
                            "Draw offer", JOptionPane.YES_NO_OPTION);
                    if (draw == JOptionPane.YES_OPTION) {
                        addWhiteMove("1/2-1/2");
                        addBlackMove("1/2-1/2");
                        writeMoves();
                        currentTurn = "done";
                        updateUI();
                        resign.removeActionListener(this);
                        offerDraw.setText("New Game");
                    }
                }
            } else {
                if (playType == 1) {
                    try {
                        socket.close();
                    } catch (Exception ex) {
                        System.out.println("server connection error");;
                    }
                }
                new ChessApp();
                dispose();
            }
        } else if (e.getSource() == music) {//button to turn music on and off
            if (music.getText().equals("Music Off")) {
                playBackgroundMusic(this.getClass().getResource("/CompSciSong.wav"));
                music.setText("Music ON");
            } else {
                clip.stop();
                music.setText("Music Off");
            }
        } else if (e.getSource() == engineMove) {//button to do an engine move
            try {
                doMove(Objects.requireNonNull(findBestMove(currentTurn, 3)));
            } catch (Exception x) {
                System.out.println("Something went wrong");
            }
        }

    }

    //code to also stop the music upon closing the window
    @Override
    public void dispose() {
        if (clip != null && clip.isRunning()) {
            clip.stop();
            clip.close();
        }
        super.dispose();
    }

    //getters and setters
    public Board getB() {
        return b;
    }

    public String getCurrentTurn() {
        return currentTurn;
    }

    public int getEnPassantTargetRow() {
        return enPassantTargetRow;
    }

    public int getEnPassantTargetCol() {
        return enPassantTargetCol;
    }

    public boolean isEnPassantPossible() {
        return enPassantPossible;
    }

    public int getPlayType() {
        return playType;
    }

    public void setCurrentTurn(String currentTurn) {
        this.currentTurn = currentTurn;
    }

    public String[] getWhiteMoves() {
        return whiteMoves;
    }

    public void setWhiteMoves(String[] whiteMoves) {
        this.whiteMoves = whiteMoves;
    }

    public void addWhiteMove(String m) {
        whiteMoves = Arrays.copyOf(whiteMoves, whiteMoves.length + 1);
        whiteMoves[whiteMoves.length - 1] = m;
    }

    public void addBlackMove(String m) {
        blackMoves = Arrays.copyOf(blackMoves, blackMoves.length + 1);
        blackMoves[blackMoves.length - 1] = m;
    }

    public String[] getBlackMoves() {
        return blackMoves;
    }

    public void setBlackMoves(String[] blackMoves) {
        this.blackMoves = blackMoves;
    }

    public boolean isFlipped() {
        return flipped;
    }

    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
    }

    public void setEnPassantTargetRow(int enPassantTargetRow) {
        this.enPassantTargetRow = enPassantTargetRow;
    }

    public void setEnPassantTargetCol(int enPassantTargetCol) {
        this.enPassantTargetCol = enPassantTargetCol;
    }

    public void setEnPassantPossible(boolean enPassantPossible) {
        this.enPassantPossible = enPassantPossible;
    }

}//END Game CLASS
