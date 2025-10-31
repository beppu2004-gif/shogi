import java.util.ArrayList;
import java.util.List;

public class GameBoard {
    private Piece[][] board;
    private final int SIZE = 9;
    private int currentPlayer = 1; // 1: 先手, -1: 後手

    // 持ち駒
    private List<Piece> handSente = new ArrayList<>(); // 先手の持ち駒（player=1）
    private List<Piece> handGote = new ArrayList<>();  // 後手の持ち駒（player=-1）

    public GameBoard() {
        board = new Piece[SIZE][SIZE];
        initializeBoard();
    }

    private void initializeBoard() {
        // 先手 (Player 1)
        board[4][8] = new Piece(Piece.Type.OU, 1);
        board[3][8] = new Piece(Piece.Type.KIN, 1);
        board[5][8] = new Piece(Piece.Type.KIN, 1);
        board[2][8] = new Piece(Piece.Type.GIN, 1);
        board[6][8] = new Piece(Piece.Type.GIN, 1);
        board[1][8] = new Piece(Piece.Type.KEI, 1);
        board[7][8] = new Piece(Piece.Type.KEI, 1);
        board[0][8] = new Piece(Piece.Type.KYO, 1);
        board[8][8] = new Piece(Piece.Type.KYO, 1);
        board[7][7] = new Piece(Piece.Type.KAKU, 1);
        board[1][7] = new Piece(Piece.Type.HISHA, 1);
        for (int i = 0; i < SIZE; i++) {
            board[i][6] = new Piece(Piece.Type.FU, 1);
        }
        // 後手 (Player -1)
        board[4][0] = new Piece(Piece.Type.GYOKU, -1);
        board[3][0] = new Piece(Piece.Type.KIN, -1);
        board[5][0] = new Piece(Piece.Type.KIN, -1);
        board[2][0] = new Piece(Piece.Type.GIN, -1);
        board[6][0] = new Piece(Piece.Type.GIN, -1);
        board[1][0] = new Piece(Piece.Type.KEI, -1);
        board[7][0] = new Piece(Piece.Type.KEI, -1);
        board[0][0] = new Piece(Piece.Type.KYO, -1);
        board[8][0] = new Piece(Piece.Type.KYO, -1);
        board[1][1] = new Piece(Piece.Type.KAKU, -1);
        board[7][1] = new Piece(Piece.Type.HISHA, -1);
        for (int i = 0; i < SIZE; i++) {
            board[i][2] = new Piece(Piece.Type.FU, -1);
        }
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public Piece getPiece(int x, int y) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) {
            return null;
        }
        return board[x][y];
    }

    public List<Piece> getHand(int player) {
        return player == 1 ? handSente : handGote;
    }

    public boolean movePiece(int startX, int startY, int endX, int endY) {
        Piece piece = getPiece(startX, startY);
        if (piece == null || piece.getPlayer() != currentPlayer) {
            return false;
        }
        Piece targetPiece = getPiece(endX, endY);
        if (targetPiece != null && targetPiece.getPlayer() == currentPlayer) {
            return false;
        }
        if (isValidMove(piece, startX, startY, endX, endY)) {
            // 取り処理: 相手駒がいれば持ち駒へ
            if (targetPiece != null && targetPiece.getPlayer() != currentPlayer) {
                captureToHand(targetPiece, currentPlayer);
            }
            board[endX][endY] = piece;
            board[startX][startY] = null;
            piece.setInHand(false); // 盤上にある
            currentPlayer *= -1;
            return true;
        }
        return false;
    }

    private void captureToHand(Piece captured, int captorPlayer) {
        // 成り解除、所有者変更、持ち駒化（相手駒のみが対象）
        captured.setPromoted(false);
        captured.setPlayer(captorPlayer);
        captured.setInHand(true);
        if (captorPlayer == 1) {
            handSente.add(captured);
        } else {
            handGote.add(captured);
        }
    }

    // --- 持ち駒打ち: 事前チェック ---
    public boolean canDrop(int player, Piece.Type type, int x, int y) {
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE) return false;
        if (board[x][y] != null) return false; // 空きマスのみ

        // 所持確認（相手から取った駒のみ手駒にある）
        List<Piece> hand = getHand(player);
        boolean hasPiece = false;
        for (Piece p : hand) {
            if (p.getType() == type && !p.isPromoted()) { hasPiece = true; break; }
        }
        if (!hasPiece) return false;

        // 行き所のない駒の禁止
        if (type == Piece.Type.FU || type == Piece.Type.KYO) {
            if ((player == 1 && y == 0) || (player == -1 && y == 8)) return false;
        }
        if (type == Piece.Type.KEI) {
            if ((player == 1 && y <= 1) || (player == -1 && y >= 7)) return false;
        }

        // 二歩禁止（同一筋に未成の自歩があるか）
        if (type == Piece.Type.FU) {
            for (int yy = 0; yy < SIZE; yy++) {
                Piece p = board[x][yy];
                if (p != null && p.getPlayer() == player && p.getType() == Piece.Type.FU && !p.isPromoted()) {
                    return false;
                }
            }
        }

        return true;
    }

    // --- 持ち駒打ち: 実行 ---
    public boolean dropPieceFromHand(int player, Piece.Type type, int x, int y) {
        if (player != currentPlayer) return false;
        if (!canDrop(player, type, x, y)) return false;
        List<Piece> hand = getHand(player);
        // 手駒から対象タイプの未成駒を1つ取り出す
        Piece drop = null;
        for (Piece p : hand) {
            if (p.getType() == type && !p.isPromoted()) { drop = p; break; }
        }
        if (drop == null) return false;
        hand.remove(drop);
        drop.setInHand(false);
        drop.setPlayer(player);
        drop.setPromoted(false); // 成った状態で打てない
        board[x][y] = drop;
        currentPlayer *= -1; // 打ったら手番終了
        return true;
    }

    private boolean isValidMove(Piece piece, int startX, int startY, int endX, int endY) {
        // 既存のロジック（成りも含む）そのまま
        Piece.Type type = piece.getType();
        int dx = endX - startX;
        int dy = endY - startY;
        int player = piece.getPlayer();

        if (piece.isPromoted()) {
            switch (type) {
                case FU:
                case KYO:
                case KEI:
                case GIN:
                    return (Math.abs(dx) <= 1 && dy == 0)
                        || (dx == 0 && dy == -player)
                        || (Math.abs(dx) == 1 && dy == -player);
                case KAKU:
                    if (Math.abs(dx) == Math.abs(dy) && dx != 0) {
                        int stepX = dx > 0 ? 1 : -1;
                        int stepY = dy > 0 ? 1 : -1;
                        for (int i = 1; i < Math.abs(dx); i++) {
                            if (board[startX + i * stepX][startY + i * stepY] != null) return false;
                        }
                        return true;
                    }
                    return Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && !(dx == 0 && dy == 0);
                case HISHA:
                    if (dx == 0 || dy == 0) {
                        if (dx == 0) {
                            int step = dy > 0 ? 1 : -1;
                            for (int i = startY + step; i != endY; i += step) {
                                if (board[startX][i] != null) return false;
                            }
                        } else {
                            int step = dx > 0 ? 1 : -1;
                            for (int i = startX + step; i != endX; i += step) {
                                if (board[i][startY] != null) return false;
                            }
                        }
                        return true;
                    }
                    return Math.abs(dx) == 1 && Math.abs(dy) == 1;
                default:
                    break;
            }
        }

        switch (type) {
            case FU:
                return dx == 0 && dy == -player;
            case KYO:
                if (dx != 0 || dy * (-player) <= 0) return false;
                for (int y = startY - player; y != endY; y -= player) {
                    if (board[startX][y] != null) return false;
                }
                return true;
            case KEI:
                return Math.abs(dx) == 1 && dy == -2 * player;
            case GIN:
                return (Math.abs(dx) == 1 && dy == -player)
                    || (dx == 0 && dy == -player)
                    || (Math.abs(dx) == 1 && dy == player);
            case KIN:
                return (Math.abs(dx) <= 1 && dy == 0)
                    || (dx == 0 && dy == -player)
                    || (Math.abs(dx) == 1 && dy == -player);
            case KAKU:
                if (Math.abs(dx) != Math.abs(dy) || dx == 0) return false;
                int stepX = dx > 0 ? 1 : -1;
                int stepY = dy > 0 ? 1 : -1;
                for (int i = 1; i < Math.abs(dx); i++) {
                    if (board[startX + i * stepX][startY + i * stepY] != null) return false;
                }
                return true;
            case HISHA:
                if (dx != 0 && dy != 0) return false;
                if (dx == 0) {
                    int step = dy > 0 ? 1 : -1;
                    for (int i = startY + step; i != endY; i += step) {
                        if (board[startX][i] != null) return false;
                    }
                } else {
                    int step = dx > 0 ? 1 : -1;
                    for (int i = startX + step; i != endX; i += step) {
                        if (board[i][startY] != null) return false;
                    }
                }
                return true;
            case OU: case GYOKU:
                return Math.abs(dx) <= 1 && Math.abs(dy) <= 1;
            default:
                return false;
        }
    }

    public int checkWinner() {
        boolean hasOU = false;
        boolean hasGYOKU = false;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Piece p = board[x][y];
                if (p == null) continue;
                if (p.getType() == Piece.Type.OU) hasOU = true;
                if (p.getType() == Piece.Type.GYOKU) hasGYOKU = true;
            }
        }
        if (!hasOU && hasGYOKU) return -1; // 後手の勝ち
        if (hasOU && !hasGYOKU) return 1;  // 先手の勝ち
        return 0; // 続行
    }
}