import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.Polygon;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class BoardPanel extends JPanel {
    private final int TILE_SIZE = 60;
    private final int BOARD_SIZE = 9;
    private final int SIDE_COLUMNS = 3; // 左右の持ち駒列数
    private final int SIDE_ROWS = 5;    // 左右の持ち駒行数（高さ4マス）
    private final int SIDE_PADDING = 8;

    private GameBoard gameBoard;
    private int selectedX = -1;
    private int selectedY = -1;
    private List<Point> movablePoints = new ArrayList<>(); // 動けるマス or 打ち候補
    private boolean gameEnded = false; // ゲーム終了状態

    private final int leftSideWidth;
    private final int rightSideWidth;
    private final int boardPixelWidth;

    private boolean selectingDrop = false;
    private Piece.Type selectedDropType = null;

    public BoardPanel(GameBoard gameBoard) {
        this.gameBoard = gameBoard;
        this.boardPixelWidth = BOARD_SIZE * TILE_SIZE;
        this.leftSideWidth = SIDE_COLUMNS * TILE_SIZE + SIDE_PADDING * 2;   // 玉側（後手）
        this.rightSideWidth = SIDE_COLUMNS * TILE_SIZE + SIDE_PADDING * 2;  // 王側（先手）
        setPreferredSize(new Dimension(leftSideWidth + boardPixelWidth + rightSideWidth, BOARD_SIZE * TILE_SIZE));
        setBackground(new Color(222, 184, 135));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (gameEnded) return; // 勝敗決着後は盤面クリック無効
                int pixelX = e.getX();
                int pixelY = e.getY();

                // 左右の手駒エリアクリック判定
                if (pixelX < leftSideWidth) {
                    // 左（玉側=-1）手駒クリック
                    handleHandClick(-1, pixelX, pixelY, true);
                    return;
                }
                if (pixelX >= leftSideWidth + boardPixelWidth) {
                    // 右（先手=1）手駒クリック
                    handleHandClick(1, pixelX - (leftSideWidth + boardPixelWidth), pixelY, false);
                    return;
                }

                // 盤上クリック
                int boardX = (pixelX - leftSideWidth) / TILE_SIZE;
                int boardY = pixelY / TILE_SIZE;

                boolean moved = false;
                if (selectingDrop) {
                    // 打ち候補中: 候補マスなら打つ
                    Point clickPoint = new Point(boardX, boardY);
                    boolean isTarget = false;
                    for (Point p : movablePoints) { if (p.equals(clickPoint)) { isTarget = true; break; } }
                    if (isTarget && selectedDropType != null) {
                        if (gameBoard.dropPieceFromHand(gameBoard.getCurrentPlayer(), selectedDropType, boardX, boardY)) {
                            moved = true; // 打ったら手番終了
                        } else {
                            JOptionPane.showMessageDialog(BoardPanel.this, "その場所には打てません。", "エラー", JOptionPane.ERROR_MESSAGE);
                        }
                    }
                    // リセット
                    selectingDrop = false;
                    selectedDropType = null;
                    movablePoints.clear();
                    selectedX = -1; selectedY = -1;
                } else {
                    if (selectedX == -1) {
                        // 1回目: 盤上の駒選択→進行可能なハイライトのみ
                        Piece piece = gameBoard.getPiece(boardX, boardY);
                        if (piece != null && piece.getPlayer() == gameBoard.getCurrentPlayer()) {
                            selectedX = boardX;
                            selectedY = boardY;
                            updateMovablePoints();
                        }
                    } else {
                        // 2回目: ハイライトされたマスなら移動、それ以外なら解除
                        Point clickPoint = new Point(boardX, boardY);
                        boolean isMovable = false;
                        for (Point p : movablePoints) {
                            if (p.equals(clickPoint)) {
                                isMovable = true;
                                break;
                            }
                        }
                        if (isMovable) {
                            // 移動実行
                            moved = gameBoard.movePiece(selectedX, selectedY, boardX, boardY);
                            if (moved) {
                                // 成り判定・選択
                                Piece movedPiece = gameBoard.getPiece(boardX, boardY);
                                if (shouldOfferPromotion(movedPiece, selectedY, boardY)) {
                                    int res = JOptionPane.showConfirmDialog(BoardPanel.this, "成りますか？", "成り", JOptionPane.YES_NO_OPTION);
                                    if (res == JOptionPane.YES_OPTION) {
                                        movedPiece.setPromoted(true);
                                    }
                                }
                            }
                        }
                        // 移動後/無効クリックどちらも選択解除＋ハイライト解除
                        selectedX = -1;
                        selectedY = -1;
                        movablePoints.clear();
                    }
                }
                repaint();
                if (moved) {
                    SwingUtilities.invokeLater(() -> {
                        int winner = gameBoard.checkWinner();
                        if (winner != 0) {
                            gameEnded = true;
                            String msg = winner == 1 ? "先手（王）が勝ちました！" : "後手（玉）が勝ちました！";
                            JOptionPane.showMessageDialog(BoardPanel.this, msg, "勝敗決着", JOptionPane.INFORMATION_MESSAGE);
                        }
                    });
                }
            }
        });
    }

    private void handleHandClick(int handPlayer, int localX, int localY, boolean isLeft) {
        // 自分の手番の手駒以外は選べない
        if (handPlayer != gameBoard.getCurrentPlayer()) return;
        int areaW = SIDE_COLUMNS * TILE_SIZE;
        int areaH = SIDE_ROWS * TILE_SIZE;
        int startX = isLeft ? SIDE_PADDING : SIDE_PADDING; // ローカル座標系
        int startY = isLeft ? SIDE_PADDING : (BOARD_SIZE * TILE_SIZE - areaH - SIDE_PADDING);
        int xIn = localX - startX;
        int yIn = localY - startY;
        if (xIn < 0 || yIn < 0 || xIn >= areaW || yIn >= areaH) return;
        int col = xIn / TILE_SIZE;
        int row = yIn / TILE_SIZE;
        int idx = row * SIDE_COLUMNS + col;
        List<Piece> hand = gameBoard.getHand(handPlayer);
        if (idx < 0 || idx >= hand.size()) return;
        Piece p = hand.get(idx);
        if (p.isPromoted()) return; // 成り駒は打てない
        // 駒種を選択して盤上の打ち候補を計算
        selectedDropType = p.getType();
        selectingDrop = true;
        selectedX = -1; selectedY = -1;
        movablePoints.clear();
        for (int y = 0; y < BOARD_SIZE; y++) {
            for (int x = 0; x < BOARD_SIZE; x++) {
                if (gameBoard.canDrop(handPlayer, selectedDropType, x, y)) {
                    movablePoints.add(new Point(x, y));
                }
            }
        }
        repaint();
    }

    private boolean shouldOfferPromotion(Piece piece, int startY, int endY) {
        if (piece == null) return false;
        if (piece.isPromoted()) return false;
        if (!piece.getType().canPromote()) return false;
        int player = piece.getPlayer();
        // 成りゾーン: 先手は0-2段、後手は6-8段
        boolean inZoneStart = (player == 1) ? (startY <= 2) : (startY >= 6);
        boolean inZoneEnd   = (player == 1) ? (endY   <= 2) : (endY   >= 6);
        return inZoneStart || inZoneEnd;
    }

    private void updateMovablePoints() {
        movablePoints.clear();
        Piece piece = gameBoard.getPiece(selectedX, selectedY);
        if (piece == null) return;
        for (int y = 0; y < BOARD_SIZE; y++) {
            for (int x = 0; x < BOARD_SIZE; x++) {
                if (gameBoard.getPiece(x, y) != null && gameBoard.getPiece(x, y).getPlayer() == piece.getPlayer()) continue;
                try {
                    java.lang.reflect.Method m = gameBoard.getClass().getDeclaredMethod("isValidMove", Piece.class, int.class, int.class, int.class, int.class);
                    m.setAccessible(true);
                    boolean valid = (boolean) m.invoke(gameBoard, piece, selectedX, selectedY, x, y);
                    if (valid) movablePoints.add(new Point(x, y));
                } catch(Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setStroke(new BasicStroke(2));

        // 左右の手駒エリア背景＋手駒描画
        drawHands(g2d);

        // 盤面を描画（左オフセット）
        g2d.setColor(Color.BLACK);
        for (int y = 0; y < BOARD_SIZE; y++) {
            for (int x = 0; x < BOARD_SIZE; x++) {
                g2d.drawRect(leftSideWidth + x * TILE_SIZE, y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        
        // 進行可能マス/打ち候補: 青系で塗りつぶし
        g2d.setColor(new Color(0, 120, 255, 90));
        for (Point p : movablePoints) {
            g2d.fillRect(leftSideWidth + p.x * TILE_SIZE, p.y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        }

        // 選択された盤上マスを強調
        if (selectedX != -1) {
            g2d.setColor(Color.YELLOW.darker());
            g2d.setStroke(new BasicStroke(4));
            g2d.drawRect(leftSideWidth + selectedX * TILE_SIZE, selectedY * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            g2d.setStroke(new BasicStroke(2));
        }

        // 盤上の駒を描画
        for (int y = 0; y < BOARD_SIZE; y++) {
            for (int x = 0; x < BOARD_SIZE; x++) {
                Piece piece = gameBoard.getPiece(x, y);
                if (piece != null) {
                    drawPieceOnBoard(g2d, piece, x, y);
                }
            }
        }
    }

    private void drawHands(Graphics2D g2d) {
        int height = BOARD_SIZE * TILE_SIZE;
        int cell = TILE_SIZE;

        // 左側（玉側: 後手 -1） 上寄せ
        List<Piece> gote = gameBoard.getHand(-1);
        drawHandArea(g2d, gote, SIDE_PADDING, SIDE_PADDING, SIDE_COLUMNS * cell, SIDE_ROWS * cell);

        // 右側（王側: 先手 1） 下寄せ
        List<Piece> sente = gameBoard.getHand(1);
        int rightStartX = leftSideWidth + boardPixelWidth + SIDE_PADDING;
        int bottomStartY = height - SIDE_ROWS * cell - SIDE_PADDING;
        drawHandArea(g2d, sente, rightStartX, bottomStartY, SIDE_COLUMNS * cell, SIDE_ROWS * cell);
    }

    private void drawHandArea(Graphics2D g2d, List<Piece> hand, int startX, int startY, int areaW, int areaH) {
        // 背景
        g2d.setColor(new Color(240, 220, 180));
        g2d.fillRect(startX - SIDE_PADDING / 2, startY - SIDE_PADDING / 2, areaW + SIDE_PADDING, areaH + SIDE_PADDING);
        g2d.setColor(Color.DARK_GRAY);
        g2d.drawRect(startX - SIDE_PADDING / 2, startY - SIDE_PADDING / 2, areaW + SIDE_PADDING, areaH + SIDE_PADDING);

        // グリッド配置
        int columns = SIDE_COLUMNS;
        int rows = SIDE_ROWS;
        int size = (int) (TILE_SIZE * 0.9);
        int cell = TILE_SIZE;
        int idx = 0;
        for (Piece p : hand) {
            int col = idx % columns;
            int row = idx / columns;
            int px = startX + col * cell + (cell - size) / 2;
            int py = startY + row * cell + (cell - size) / 2;
            if (row >= rows) break; // 表示領域外は省略
            drawPieceWithSize(g2d, p, px, py, size);
            idx++;
        }
    }

    private void drawPieceOnBoard(Graphics2D g2d, Piece piece, int boardX, int boardY) {
        int px = leftSideWidth + boardX * TILE_SIZE;
        int py = boardY * TILE_SIZE;
        drawPieceWithSize(g2d, piece, px, py, TILE_SIZE);
    }

    private void drawPieceWithSize(Graphics2D g2d, Piece piece, int px, int py, int size) {
        int m = Math.max(2, size / 12); // マージン
        int w = size - 2 * m;
        int h = size - 2 * m;

        // 一般的な将棋駒の五角形
        int topX = px + m + w / 2;
        int topY = py + m;
        int shoulderOffsetX = (int) Math.round(w * 0.18);
        int shoulderY = py + m + (int) Math.round(h * 0.30);
        int baseY = py + m + h;

        int baseLeftX = px + m;
        int baseRightX = px + m + w;
        int shoulderLeftX = px + m + shoulderOffsetX;
        int shoulderRightX = px + m + w - shoulderOffsetX;

        int[] xPoints = { baseLeftX, baseRightX, shoulderRightX, topX, shoulderLeftX };
        int[] yPoints = { baseY, baseY, shoulderY, topY, shoulderY };
        Polygon shape = new Polygon(xPoints, yPoints, 5);

        AffineTransform old = g2d.getTransform();
        if (piece.getPlayer() == -1) {
            g2d.translate(px + size / 2, py + size / 2);
            g2d.rotate(Math.PI);
            g2d.translate(-(px + size / 2), -(py + size / 2));
        }

        // 塗りと枠
        g2d.setColor(new Color(255, 245, 220));
        g2d.fill(shape);
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        g2d.draw(shape);

        // 駒の文字（成りは赤）
        Font font = new Font("MS Gothic", Font.BOLD, Math.max(12, size / 3));
        g2d.setFont(font);
        FontMetrics fm = g2d.getFontMetrics();
        String name = piece.getName();
        int textWidth = fm.stringWidth(name);
        int textX = px + (size - textWidth) / 2;
        int textY = py + fm.getAscent() + (size - fm.getHeight()) / 2;
        g2d.setColor(piece.isPromoted() ? Color.RED : Color.BLACK);
        g2d.drawString(name, textX, textY);

        g2d.setTransform(old);
    }
}