public class Piece {
    public enum Type {
        FU("歩", "と"), KYO("香", "成香"), KEI("桂", "成桂"), GIN("銀", "成銀"),
        KIN("金", null), KAKU("角", "馬"), HISHA("飛", "竜"), OU("王", null), GYOKU("玉", null);

        private final String normalName;
        private final String promotedName;
        Type(String normalName, String promotedName) {
            this.normalName = normalName;
            this.promotedName = promotedName;
        }
        public String getNormalName() { return normalName; }
        public String getPromotedName() { return promotedName; }
        public boolean canPromote() { return promotedName != null; }
    }

    private Type type;
    private int player; // 1: 先手, -1: 後手
    private boolean promoted;
    private boolean inHand;

    public Piece(Type type, int player) {
        this(type, player, false, false);
    }
    public Piece(Type type, int player, boolean promoted, boolean inHand) {
        this.type = type;
        this.player = player;
        this.promoted = promoted;
        this.inHand = inHand;
    }
    public Type getType() {
        return type;
    }
    public boolean isPromoted() {
        return promoted;
    }
    public void setPromoted(boolean promoted) {
        this.promoted = promoted;
    }
    public int getPlayer() {
        return player;
    }
    public void setPlayer(int player) {
        this.player = player;
    }
    public boolean isInHand() {
        return inHand;
    }
    public void setInHand(boolean inHand) {
        this.inHand = inHand;
    }
    public String getName() {
        if (promoted && type.getPromotedName() != null) {
            return type.getPromotedName();
        }
        return type.getNormalName();
    }
}