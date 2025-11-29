package main;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import piece.Bishop;
import piece.King;
import piece.Knight;
import piece.Pawn;
import piece.Piece;
import piece.Queen;
import piece.Rook;

public class GamePanel extends JPanel implements Runnable {
    public static final int width = 1100;
    public static final int height = 800;
    final int FPS = 60;
    private Thread gameThread;
    Board board = new Board();
    Mouse mouse = new Mouse();

    public static List<Piece> pieces = new ArrayList<>();
    public static List<Piece> simPieces = new ArrayList<>();
    ArrayList<Piece> proPieces = new ArrayList<>();
    Piece activeP, checkingP;
    public static Piece castlingP;

    // color
    public static final int WHITE = 0;
    public static final int BLACK = 1;
    int currentColor = WHITE;

    // boolean
    boolean canMove;
    boolean validSquare;
    boolean promotion;
    boolean gameover;
    boolean stalemate;
    boolean dialogShown;
    BufferedImage backgroundImage;
    boolean aiMode = false;

    // =================================================================================
    // CÁC NÂNG CẤP AI (PHẪU THUẬT TỪ AIPlayer.java)
    // =================================================================================

    /**
     * Độ sâu tìm kiếm của AI (Search Depth).
     * Mức 4 với Move Ordering là mức "Khó" (Hard) rất tốt và nhanh.
     */
    private static final int AI_SEARCH_DEPTH = 4;

    // Giá trị (centipawns) cho mỗi quân cờ để đánh giá
    private static final int PAWN_VALUE = 100;
    private static final int KNIGHT_VALUE = 320;
    private static final int BISHOP_VALUE = 330;
    private static final int ROOK_VALUE = 500;
    private static final int QUEEN_VALUE = 900;
    private static final int KING_VALUE = 20000;

    // --- Bảng điểm vị trí (Piece-Square Tables) - Lấy từ AIPlayer.java ---
    // AI sẽ biết đặt quân ở đâu là tốt nhất
    private static final int[] PAWN_PST = {0,0,0,0,0,0,0,0,50,50,50,50,50,50,50,50,10,10,20,30,30,20,10,10,5,5,10,25,25,10,5,5,0,0,0,20,20,0,0,0,5,-5,-10,0,0,-10,-5,5,5,10,10,-20,-20,10,10,5,0,0,0,0,0,0,0,0};
    private static final int[] KNIGHT_PST = {-50,-40,-30,-30,-30,-30,-40,-50,-40,-20,0,0,0,0,-20,-40,-30,0,10,15,15,10,0,-30,-30,5,15,20,20,15,5,-30,-30,0,15,20,20,15,0,-30,-30,5,10,15,15,10,5,-30,-40,-20,0,5,5,0,-20,-40,-50,-40,-30,-30,-30,-30,-40,-50};
    private static final int[] BISHOP_PST = {-20,-10,-10,-10,-10,-10,-10,-20,-10,0,0,0,0,0,0,-10,-10,0,5,10,10,5,0,-10,-10,5,5,10,10,5,5,-10,-10,0,10,10,10,10,0,-10,-10,10,10,10,10,10,10,-10,-10,5,0,0,0,0,5,-10,-20,-10,-10,-10,-10,-10,-10,-20};
    private static final int[] ROOK_PST = {0,0,0,0,0,0,0,0,5,10,10,10,10,10,10,5,-5,0,0,0,0,0,0,-5,-5,0,0,0,0,0,0,-5,-5,0,0,0,0,0,0,-5,-5,0,0,0,0,0,0,-5,-5,0,0,0,0,0,0,-5,0,0,0,5,5,0,0,0};
    private static final int[] QUEEN_PST = {-20,-10,-10,-5,-5,-10,-10,-20,-10,0,0,0,0,0,0,-10,-10,0,5,5,5,5,0,-10,-5,0,5,5,5,5,0,-5,0,0,5,5,5,5,0,-5,-10,5,5,5,5,5,0,-10,-10,0,5,0,0,0,0,-10,-20,-10,-10,-5,-5,-10,-10,-20};
    private static final int[] KING_PST = {-30,-40,-40,-50,-50,-40,-40,-30,-30,-40,-40,-50,-50,-40,-40,-30,-30,-40,-40,-50,-50,-40,-40,-30,-30,-40,-40,-50,-50,-40,-40,-30,-20,-30,-30,-40,-40,-30,-30,-20,-10,-20,-20,-20,-20,-20,-20,-10,20,20,0,0,0,0,20,20,20,30,10,0,0,10,30,20};
    // Điểm thưởng cho nhập thành (lấy từ AIPlayer.java)
    private static final int CASTLING_BONUS = -100;

    /**
     * Lớp Move nội bộ, NÂNG CẤP để chứa điểm (score) cho việc sắp xếp nước đi.
     */
    private static class Move {
        Piece piece;
        int col, row;
        int score; // Điểm của nước đi (cao hơn sẽ được ưu tiên)

        Move(Piece piece, int col, int row) {
            this.piece = piece;
            this.col = col;
            this.row = row;
            this.score = 0; // Sẽ được tính sau
        }
    }
    
    /**
     * [MỚI] Hàm trợ giúp lấy giá trị vật chất của quân cờ.
     */
    private int getPieceValue(Type type) {
        switch (type) {
            case PAWN:   return PAWN_VALUE;
            case KNIGHT: return KNIGHT_VALUE;
            case BISHOP: return BISHOP_VALUE;
            case ROOK:   return ROOK_VALUE;
            case QUEEN:  return QUEEN_VALUE;
            case KING:   return KING_VALUE;
            default:     return 0;
        }
    }

    /**
     * [MỚI] Hàm lấy điểm vị trí từ bảng PST.
     * Được điều chỉnh để phù hợp với hệ tọa độ của GamePanel.
     */
    private int getPositionalValue(Piece piece, int col, int row) {
        int index;
        if (piece.color == WHITE) {
            // Bảng điểm của quân Trắng
            index = row * 8 + col;
        } else {
            // Bảng điểm của quân Đen (đảo ngược)
            index = (7 - row) * 8 + col;
        }

        switch (piece.type) {
            case PAWN:   return PAWN_PST[index];
            case KNIGHT: return KNIGHT_PST[index];
            case BISHOP: return BISHOP_PST[index];
            case ROOK:   return ROOK_PST[index];
            case QUEEN:  return QUEEN_PST[index];
            case KING:   return KING_PST[index];
            default:     return 0;
        }
    }

    /**
     * [MỚI] Hàm chấm điểm cho một nước đi để sắp xếp (Move Ordering).
     * Ưu tiên cao cho các nước ăn quân giá trị cao (MVV-LVA).
     */
    private int scoreMove(Piece attacker, int targetCol, int targetRow) {
        int score = 0;
        Piece captured = null;
        
        // Tìm quân cờ bị ăn
        // Phải duyệt qua simPieces vì hittingP chưa được set
        for (Piece p : simPieces) {
            if (p.col == targetCol && p.row == targetRow && p.color != attacker.color) {
                captured = p;
                break;
            }
        }

        if (captured != null) {
            // Kỹ thuật MVV-LVA (Most Valuable Victim - Least Valuable Attacker)
            // Lấy 10 * giá trị quân bị ăn - giá trị quân ăn
            score += 10 * getPieceValue(captured.type) - getPieceValue(attacker.type);
        }

        // Thưởng cho thăng cấp (promotion)
        if (attacker.type == Type.PAWN) {
            if (attacker.color == WHITE && targetRow == 0) {
                score += QUEEN_VALUE;
            } else if (attacker.color == BLACK && targetRow == 7) {
                score += QUEEN_VALUE;
            }
        }
        
        return score;
    }

    /**
     * Hàm đánh giá bàn cờ (Evaluation Function) - ĐÃ NÂNG CẤP.
     * Hiện tại đã bao gồm cả VẬT CHẤT + VỊ TRÍ.
     */
    private int evaluateBoard(List<Piece> board) {
        int score = 0;
        
        for (Piece p : board) {
            // 1. Tính giá trị vật chất
            int materialValue = getPieceValue(p.type);
            
            // 2. Tính giá trị vị trí (lấy từ PST)
            int positionalValue = getPositionalValue(p, p.col, p.row);

            int totalValue = materialValue + positionalValue;
            
            if (p.color == WHITE) {
                score -= totalValue; // Từ góc nhìn của AI (Đen)
            } else {
                score += totalValue; // Từ góc nhìn của AI (Đen)
            }
        }
        return score;
    }

    /**
     * Thuật toán Minimax với cắt tỉa Alpha-Beta (ĐÃ NÂNG CẤP).
     * Hiện tại sử dụng Sắp xếp nước đi (Move Ordering) để tăng tốc độ.
     */
    private int minimax(int depth, int alpha, int beta, boolean isMaximizingPlayer) {
        if (depth == 0) {
            return evaluateBoard(simPieces);
        }

        // Tạo danh sách các nước đi hợp lệ
        // Nâng cấp: Các nước đi này BÂY GIỜ đã được sắp xếp
        List<Move> legalMoves = generateLegalMoves(isMaximizingPlayer ? BLACK : WHITE);
        
        if (legalMoves.isEmpty()) {
            if (isKingChecked()) {
                return isMaximizingPlayer ? -KING_VALUE * 10 : KING_VALUE * 10;
            } else {
                return 0; // Hòa cờ
            }
        }

        if (isMaximizingPlayer) { // Lượt AI (Đen)
            int maxEval = Integer.MIN_VALUE;
            for (Move move : legalMoves) { // Các nước đi đã được sắp xếp
                // 1. Thực hiện nước đi
                Piece pieceToMove = move.piece;
                int origCol = pieceToMove.col;
                int origRow = pieceToMove.row;
                pieceToMove.canMove(move.col, move.row);
                Piece capturedPiece = pieceToMove.hittingP;

                if (capturedPiece != null) simPieces.remove(capturedPiece.getIndex());
                pieceToMove.col = move.col;
                pieceToMove.row = move.row;

                // 2. Gọi đệ quy
                int eval = minimax(depth - 1, alpha, beta, false);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);

                // 3. Hoàn tác nước đi
                pieceToMove.col = origCol;
                pieceToMove.row = origRow;
                if (capturedPiece != null) simPieces.add(capturedPiece);

                // 4. Cắt tỉa Alpha-Beta
                if (beta <= alpha) {
                    break;
                }
            }
            return maxEval;
        } else { // Lượt Người (Trắng)
            int minEval = Integer.MAX_VALUE;
            for (Move move : legalMoves) { // Các nước đi đã được sắp xếp
                // 1. Thực hiện nước đi
                Piece pieceToMove = move.piece;
                int origCol = pieceToMove.col;
                int origRow = pieceToMove.row;
                pieceToMove.canMove(move.col, move.row);
                Piece capturedPiece = pieceToMove.hittingP;

                if (capturedPiece != null) simPieces.remove(capturedPiece.getIndex());
                pieceToMove.col = move.col;
                pieceToMove.row = move.row;

                // 2. Gọi đệ quy
                int eval = minimax(depth - 1, alpha, beta, true);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);

                // 3. Hoàn tác nước đi
                pieceToMove.col = origCol;
                pieceToMove.row = origRow;
                if (capturedPiece != null) simPieces.add(capturedPiece);

                // 4. Cắt tỉa Alpha-Beta
                if (beta <= alpha) {
                    break;
                }
            }
            return minEval;
        }
    }

    /**
     * Phương thức `makeAIMove` (ĐÃ NÂNG CẤP).
     * Hiện tại đã thêm "Thưởng Nhập thành".
     */
    private void makeAIMove() {
        Move bestMove = null;
        int bestValue = Integer.MIN_VALUE;

        // 1. Tạo các nước đi hợp lệ (đã được sắp xếp)
        List<Move> legalMoves = generateLegalMoves(currentColor);

        // 2. Lặp qua từng nước đi ở cấp độ gốc
        for (Move move : legalMoves) {
            
            // 2.1. Thực hiện nước đi
            Piece pieceToMove = move.piece;
            int origCol = pieceToMove.col;
            int origRow = pieceToMove.row;
            pieceToMove.canMove(move.col, move.row);
            Piece capturedPiece = pieceToMove.hittingP;

            if (capturedPiece != null) simPieces.remove(capturedPiece.getIndex());
            pieceToMove.col = move.col;
            pieceToMove.row = move.row;
            checkCastling();
            if (castlingP != null) castlingP.updatePosition(); // Tạm thời cập nhật castlingP

            // 2.2. Gọi Minimax cho lượt của đối thủ
            int moveValue = minimax(AI_SEARCH_DEPTH - 1, Integer.MIN_VALUE, Integer.MAX_VALUE, false);

            // 2.3. Hoàn tác nước đi
            if (castlingP != null) {
                castlingP.col = castlingP.preCol;
                castlingP.x = castlingP.getX(castlingP.col);
                castlingP = null;
            }
            pieceToMove.col = origCol;
            pieceToMove.row = origRow;
            if (capturedPiece != null) simPieces.add(capturedPiece);
            
            // 2.4. [MỚI] Thêm điểm thưởng cho nhập thành (lấy từ AIPlayer.java)
            if (pieceToMove.type == Type.KING && Math.abs(origCol - move.col) == 2) {
                moveValue += CASTLING_BONUS;
            }

            // 2.5. Cập nhật nước đi tốt nhất
            if (moveValue > bestValue) {
                bestValue = moveValue;
                bestMove = move;
            }
        }

        // 3. Thực hiện nước đi tốt nhất
        if (bestMove != null) {
            activeP = bestMove.piece;
            activeP.col = bestMove.col;
            activeP.row = bestMove.row;
            
            activeP.canMove(activeP.col, activeP.row); // Đặt hittingP
            if (activeP.hittingP != null) {
                simPieces.remove(activeP.hittingP.getIndex());
            }
            checkCastling();
            activeP.updatePosition();
            if (castlingP != null) {
                castlingP.updatePosition();
            }

            if (canPromote()) {
                simPieces.add(new Queen(currentColor, activeP.col, activeP.row));
                simPieces.remove(activeP.getIndex());
                promotion = false;
            }

            copyPieces(simPieces, pieces);
            isKingChecked();
            changePlayer();

            if (isKingChecked() && isCheckmate()) {
                gameover = true;
            } else if (isStealMate() && !isKingChecked()) {
                stalemate = true;
            }
            if ((gameover || stalemate) && !dialogShown) {
                showGameOverDialog();
                dialogShown = true;
            }
        } else {
            if (isKingChecked()) {
                gameover = true;
            } else {
                stalemate = true;
            }
            if ((gameover || stalemate) && !dialogShown) {
                showGameOverDialog();
                dialogShown = true;
            }
        }
    }

    /**
     * Phương thức trợ giúp (helper) để tạo các nước đi hợp lệ (ĐÃ NÂNG CẤP).
     * Hiện tại sẽ chấm điểm và SẮP XẾP các nước đi.
     */
    private List<Move> generateLegalMoves(int color) {
        List<Move> legalMoves = new ArrayList<>();
        List<Piece> currentPieces = new ArrayList<>(simPieces);

        for (Piece piece : currentPieces) {
            if (piece.color == color) {
                int origCol = piece.col;
                int origRow = piece.row;
                
                for (int c = 0; c < 8; c++) {
                    for (int r = 0; r < 8; r++) {
                        
                        piece.col = c;
                        piece.row = r;
                        
                        if (piece.canMove(c, r)) {
                            List<Piece> originalSimPieces = new ArrayList<>(simPieces);
                            
                            if (piece.hittingP != null) {
                                simPieces.remove(piece.hittingP.getIndex());
                            }
                            checkCastling();

                            if (!isIllegal(piece) && !opponentCanCaptureKing()) {
                                // [MỚI] Chấm điểm và thêm vào danh sách
                                Move newMove = new Move(piece, c, r);
                                newMove.score = scoreMove(piece, c, r);
                                legalMoves.add(newMove);
                            }
                            
                            copyPieces(originalSimPieces, simPieces);
                        }
                        
                        piece.col = origCol;
                        piece.row = origRow;
                        piece.hittingP = null; 
                        // Hoàn tác castlingP nếu có
                        if (castlingP != null) {
                            castlingP.col = castlingP.preCol;
                            castlingP.x = castlingP.getX(castlingP.col);
                            castlingP = null;
                        }
                    }
                }
            }
        }

        // [MỚI] Sắp xếp các nước đi (điểm cao nhất lên đầu)
        // Điều này giúp Alpha-Beta Pruning hiệu quả hơn RẤT NHIỀU
        legalMoves.sort((m1, m2) -> Integer.compare(m2.score, m1.score));
        
        return legalMoves;
    }


    // =================================================================================
    // CÁC PHƯƠNG THỨC GỐC CỦA GamePanel (GIỮ NGUYÊN)
    // =================================================================================

    public GamePanel(boolean aiMode) {
        this.aiMode = aiMode;
        setPreferredSize(new Dimension(width, height));
        setBackground(Color.BLACK);
        addMouseMotionListener(mouse);
        addMouseListener(mouse);

        setPieces();
        backgroundImage = getImage("/piece/GAME_END");
        copyPieces(pieces, simPieces);
    }

    public void launchGame() {
        gameThread = new Thread(this, "GameLoop");
        gameThread.start();
    }

    public void setPieces() {
        pieces.add(new Pawn(WHITE, 0, 6));
        pieces.add(new Pawn(WHITE, 1, 6));
        pieces.add(new Pawn(WHITE, 2, 6));
        pieces.add(new Pawn(WHITE, 3, 6));
        pieces.add(new Pawn(WHITE, 4, 6));
        pieces.add(new Pawn(WHITE, 5, 6));
        pieces.add(new Pawn(WHITE, 6, 6));
        pieces.add(new Pawn(WHITE, 7, 6));
        pieces.add(new Rook(WHITE, 0, 7));
        pieces.add(new Rook(WHITE, 7, 7));
        pieces.add(new Knight(WHITE, 1, 7));
        pieces.add(new Knight(WHITE, 6, 7));
        pieces.add(new Bishop(WHITE, 2, 7));
        pieces.add(new Bishop(WHITE, 5, 7));
        pieces.add(new King(WHITE, 4, 7));
        pieces.add(new Queen(WHITE, 3, 7));

        pieces.add(new Pawn(BLACK, 0, 1));
        pieces.add(new Pawn(BLACK, 1, 1));
        pieces.add(new Pawn(BLACK, 2, 1));
        pieces.add(new Pawn(BLACK, 3, 1));
        pieces.add(new Pawn(BLACK, 4, 1));
        pieces.add(new Pawn(BLACK, 5, 1));
        pieces.add(new Pawn(BLACK, 6, 1));
        pieces.add(new Pawn(BLACK, 7, 1));
        pieces.add(new Rook(BLACK, 0, 0));
        pieces.add(new Rook(BLACK, 7, 0));
        pieces.add(new Knight(BLACK, 1, 0));
        pieces.add(new Knight(BLACK, 6, 0));
        pieces.add(new Bishop(BLACK, 2, 0));
        pieces.add(new Bishop(BLACK, 5, 0));
        pieces.add(new King(BLACK, 4, 0));
        pieces.add(new Queen(BLACK, 3, 0));
    }

    private BufferedImage getImage(String imagePath) {
        BufferedImage image = null;
        try {
            image = ImageIO.read(getClass().getResourceAsStream(imagePath + ".png"));
        } catch (IOException e) {
            e.printStackTrace();
        }
        return image;
    }

    private void copyPieces(List<Piece> source, List<Piece> target) {
        target.clear();
        for (Piece p : source) {
            target.add(p);
        }
    }

    @Override
    public void run() {
        final double drawInterval = 1_000_000_000.0 / FPS;
        double delta = 0;
        long lastTime = System.nanoTime();

        while (true) {
            long currentTime = System.nanoTime();
            delta += (currentTime - lastTime) / drawInterval;
            lastTime = currentTime;
            if (delta >= 1) {
                update();
                repaint();
                delta--;
            } else {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private void update() {
        if (promotion) {
            promoting();
        } else if (!gameover && !stalemate) {
            if (aiMode && currentColor == BLACK) {
                makeAIMove();
            }

            if (!aiMode || (aiMode && currentColor == WHITE)) {
                if (mouse.pressed) {
                    if (activeP == null) {
                        for (Piece piece : simPieces) {
                            if (piece.color == currentColor && piece.col == mouse.x / Board.SQUARE_SIZE
                                    && piece.row == mouse.y / Board.SQUARE_SIZE) {
                                activeP = piece;
                            }
                        }
                    } else {
                        simulate();
                    }
                } else {
                    if (activeP != null) {
                        if (validSquare) {
                            copyPieces(simPieces, pieces);
                            activeP.updatePosition();
                            if (castlingP != null) {
                                castlingP.updatePosition();
                            }
                            if (isKingChecked() && isCheckmate()) {
                                gameover = true;
                            } else if (isStealMate() && !isKingChecked()) {
                                stalemate = true;
                            } else {

                                if (canPromote()) {
                                    promotion = true;
                                } else {
                                    changePlayer();
                                }
                            }

                            if ((gameover || stalemate) && !dialogShown) {
                                showGameOverDialog();
                                dialogShown = true;
                            }

                        } else {
                            copyPieces(pieces, simPieces);
                            activeP.resetPosition();
                            activeP = null;
                        }
                    }
                }
            }
        }
    }
    
    private void simulate() {
        canMove = false;
        validSquare = false;
        copyPieces(pieces, simPieces);

        if (castlingP != null) {
            castlingP.col = castlingP.preCol;
            castlingP.x = castlingP.getX(castlingP.col);
            castlingP = null;
        }
        activeP.x = mouse.x - Board.HALF_SQUARE_SIZE;
        activeP.y = mouse.y - Board.HALF_SQUARE_SIZE;
        activeP.col = activeP.getCol(activeP.x);
        activeP.row = activeP.getRow(activeP.y);
        if (activeP.canMove(activeP.col, activeP.row)) {
            canMove = true;
            if (activeP.hittingP != null) {
                simPieces.remove(activeP.hittingP.getIndex());
            }
            checkCastling();
            if (!isIllegal(activeP) && !opponentCanCaptureKing()) {
                validSquare = true;
            }
        }
    }

    private void changePlayer() {
        if (currentColor == WHITE) {
            currentColor = BLACK;
            for (Piece p : pieces) {
                if (p.color == BLACK) {
                    p.twoStepped = false;
                }
            }
        } else {
            currentColor = WHITE;
            for (Piece p : pieces) {
                if (p.color == WHITE) {
                    p.twoStepped = false;
                }
            }
        }
        activeP = null;
    }

    private boolean isIllegal(Piece king) {
        if (king.type == Type.KING) {
            for (Piece p : simPieces) {
                if (p.color != king.color && p.canMove(king.col, king.row)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean opponentCanCaptureKing() {
        Piece king = getKing(false);
        if (king == null) return false;
        for (Piece p : simPieces) {
            if (p.color != king.color && p.canMove(king.col, king.row)) {
                return true;
            }
        }
        return false;
    }

    private boolean isKingChecked() {
        Piece king = getKing(true);
        if (king == null) return false; 
        
        for (Piece p : simPieces) {
            if (p.color != king.color && p.canMove(king.col, king.row)) {
                checkingP = p;
                return true;
            }
        }
        checkingP = null;
        return false;
    }

    private Piece getKing(boolean opponent) {
        Piece king = null;
        for (Piece p : simPieces) {
            if (p.type == Type.KING) {

                if (opponent) {
                    if (p.color != currentColor) {
                        king = p;
                    }
                } else {
                    if (p.color == currentColor) {
                        king = p;
                    }
                }
            }
        }
        return king;
    }

    private boolean isCheckmate() {
        Piece king = getKing(true);
        if (king == null) return false;

        if (kingCanMove(king)) {
            return false;
        } else {
            if (checkingP == null) {
                 if (!isKingChecked()) return false;
                 if (checkingP == null) return false;
            }

            int colDiff = Math.abs(checkingP.col - king.col);
            int rowDiff = Math.abs(checkingP.row - king.row);
            if (colDiff == 0) {
                if (checkingP.row < king.row) {
                    for (int r = checkingP.row; r < king.row; r++) {
                        for (Piece p : simPieces) {
                            if (p != king && p.color != currentColor && p.canMove(checkingP.col, r))
                                return false;
                        }
                    }
                }
                if (checkingP.row > king.row) {
                    for (int r = checkingP.row; r > king.row; r--) {
                        for (Piece p : simPieces) {
                            if (p != king && p.color != currentColor && p.canMove(checkingP.col, r))
                                return false;
                        }
                    }
                }
            } else if (rowDiff == 0) {
                if (checkingP.col < king.col) {
                    for (int c = checkingP.col; c < king.col; c++) {
                        for (Piece p : simPieces) {
                            if (p != king && p.color != currentColor && p.canMove(c, checkingP.row))
                                return false;
                        }
                    }
                }
                if (checkingP.col > king.col) {
                    for (int c = checkingP.col; c > king.col; c--) {
                        for (Piece p : simPieces) {
                            if (p != king && p.color != currentColor && p.canMove(c, checkingP.row))
                                return false;
                        }
                    }
                }
            } else if (colDiff == rowDiff) {
                if (checkingP.row < king.row) {
                    if (checkingP.col < king.col) {
                        for (int c = checkingP.col, r = checkingP.row; c < king.col; c++, r++) {
                            for (Piece p : simPieces) {
                                if (p != king && p.color != currentColor && p.canMove(c, r))
                                    return false;
                            }
                        }
                    }
                    if (checkingP.col > king.col) {
                        for (int c = checkingP.col, r = checkingP.row; c > king.col; c--, r++) {
                            for (Piece p : simPieces) {
                                if (p != king && p.color != currentColor && p.canMove(c, r))
                                    return false;
                            }
                        }
                    }
                }
                if (checkingP.row > king.row) {
                    if (checkingP.col < king.col) {
                        for (int c = checkingP.col, r = checkingP.row; c < king.col; c++, r--) {
                            for (Piece p : simPieces) {
                                if (p != king && p.color != currentColor && p.canMove(c, r))
                                    return false;
                            }
                        }
                    }
                    if (checkingP.col > king.col) {
                        for (int c = checkingP.col, r = checkingP.row; c > king.col; c--, r--) {
                            for (Piece p : simPieces) {
                                if (p != king && p.color != currentColor && p.canMove(c, r))
                                    return false;
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    private boolean kingCanMove(Piece king) {
        if (isValidMove(king, -1, -1)) {
            return true;
        }
        if (isValidMove(king, 0, -1)) {
            return true;
        }
        if (isValidMove(king, 1, -1)) {
            return true;
        }
        if (isValidMove(king, -1, 0)) {
            return true;
        }
        if (isValidMove(king, -1, 1)) {
            return true;
        }
        if (isValidMove(king, 1, 0)) {
            return true;
        }
        if (isValidMove(king, 0, 1)) {
            return true;
        }
        if (isValidMove(king, 1, 1)) {
            return true;
        }
        return false;
    }

    private boolean isValidMove(Piece king, int colPlus, int rowPlus) {
        boolean isValidMove = false;
        king.col += colPlus;
        king.row += rowPlus;
        if (king.canMove(king.col, king.row)) {
            if (king.hittingP != null) {
                simPieces.remove(king.hittingP.getIndex());
            }
            if (!isIllegal(king)) {
                isValidMove = true;
            }
        }
        king.resetPosition();
        copyPieces(pieces, simPieces);
        return isValidMove;
    }

    private boolean isStealMate() {
        int cnt = 0;
        for (Piece p : simPieces) {
            if (p.color != currentColor) {
                cnt += 1;
            }
        }
        if (cnt == 1) {
            Piece king = getKing(true);
            if (king != null && !kingCanMove(king)) {
                return true;
            }
        }
        return false;
    }

    private void checkCastling() {
        if (castlingP != null) {
            if (castlingP.col == 0) {
                castlingP.col += 3;
            } else if (castlingP.col == 7) {
                castlingP.col -= 2;
            }
            castlingP.x = castlingP.getX(castlingP.col);
        }
    }

    private boolean canPromote() {
        if (activeP.type == Type.PAWN) {
            if (currentColor == WHITE && activeP.row == 0 || currentColor == BLACK && activeP.row == 7) {
                proPieces.clear();
                proPieces.add(new Rook(currentColor, 9, 2));
                proPieces.add(new Knight(currentColor, 9, 3));
                proPieces.add(new Bishop(currentColor, 9, 4));
                proPieces.add(new Queen(currentColor, 9, 5));
                return true;
            }
        }
        return false;
    }

    private void promoting() {
        if (mouse.pressed) {
            for (Piece p : proPieces) {
                if (p.col == mouse.x / Board.SQUARE_SIZE && p.row == mouse.y / Board.SQUARE_SIZE) {
                    switch (p.type) {
                        case ROOK:
                            simPieces.add(new Rook(currentColor, activeP.col, activeP.row));
                            break;
                        case KNIGHT:
                            simPieces.add(new Knight(currentColor, activeP.col, activeP.row));
                            break;
                        case BISHOP:
                            simPieces.add(new Bishop(currentColor, activeP.col, activeP.row));
                            break;
                        case QUEEN:
                            simPieces.add(new Queen(currentColor, activeP.col, activeP.row));
                            break;
                        default:
                            break;
                    }
                    simPieces.remove(activeP.getIndex());
                    copyPieces(simPieces, pieces);
                    promotion = false;
                    isKingChecked();
                    changePlayer();
                }
            }
        }
    }

    private void showGameOverDialog() {
        String winner = "";
        if (gameover) {
            winner = (currentColor == WHITE) ? "White Wins Checkmate!" : "Black Wins Checkmate!";
        } else if (stalemate) {
            winner = "Stalemate! Draw";
        }

        String message = "GAME OVER: " + winner + "\nPlay again?";
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (backgroundImage != null) {
                    g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };
        if (backgroundImage != null) {
            panel.setPreferredSize(new Dimension(500, 400));
        }
        panel.setLayout(new BorderLayout());
        JLabel label = new JLabel("<html><center>" + "<div style='padding: 23px; font-size:18px;'>"
                + message.replace("\n", "<br>") + "</div></center></html>");
        label.setHorizontalAlignment(JLabel.CENTER);
        label.setForeground(Color.WHITE);
        panel.add(label, BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(this, panel, "Game Over", JOptionPane.YES_NO_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.YES_OPTION) {
            resetGame();
        }
    }

    private void resetGame() {
        pieces.clear();
        setPieces();
        copyPieces(pieces, simPieces);
        currentColor = WHITE;
        gameover = false;
        stalemate = false;
        promotion = false;
        activeP = null;
        checkingP = null;
        castlingP = null;
        dialogShown = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        board.draw(g2);

        for (Piece p : simPieces) {
            p.draw(g2);
        }

        if (activeP != null) {
            if (canMove) {
                if (isIllegal(activeP) || opponentCanCaptureKing()) {
                    g2.setColor(Color.RED);
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
                    g2.fillRect(activeP.col * Board.SQUARE_SIZE, activeP.row * Board.SQUARE_SIZE, Board.SQUARE_SIZE,
                            Board.SQUARE_SIZE);
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                } else {
                    g2.setColor(Color.DARK_GRAY);
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.7f));
                    g2.fillRect(activeP.col * Board.SQUARE_SIZE, activeP.row * Board.SQUARE_SIZE, Board.SQUARE_SIZE,
                            Board.SQUARE_SIZE);
                    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
                }
            }

            activeP.draw(g2);
        }
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(new Font("Book Antiqua", Font.PLAIN, 36));
        g2.setColor(Color.WHITE);

        if (promotion) {
            g2.drawString("Promoting---", 840, 150);
            for (Piece p : proPieces) {
                g2.drawImage(p.image, p.x, p.y, Board.SQUARE_SIZE, Board.SQUARE_SIZE, null);
            }
        } else {
            if (currentColor == WHITE) {
                g2.drawString("White's Turn", 840, 500);
                if (checkingP != null && checkingP.color == BLACK) {
                    g2.setColor(Color.RED);
                    g2.drawString("WHITE", 840, 650);
                    g2.drawString("is checked", 840, 700);

                }
            } else {
                g2.drawString("Black's Turn", 840, 250);
                if (checkingP != null && checkingP.color == WHITE) {
                    g2.setColor(Color.RED);
                    g2.drawString("BLACK", 840, 100);
                    g2.drawString("is checked", 840, 150);

                }
            }
        }
        if (gameover) {
            String s = "";
            if (currentColor == WHITE) {
                s = "White Wins";
            } else {
                s = "Black Wins";
            }
            g2.setFont(new Font("Arial", Font.PLAIN, 120));
            g2.setColor(Color.BLUE);
            g2.drawString(s, 200, 420);
        }
        if (stalemate) {
            g2.setFont(new Font("Arial", Font.PLAIN, 120));
            g2.setColor(Color.YELLOW);
            g2.drawString("_DRAW_", 200, 420);
        }

    }
}