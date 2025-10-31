import javax.swing.JFrame;
import java.awt.BorderLayout;

public class ShogiGame {
    public static void main(String[] args) {
        JFrame frame = new JFrame("将棋ゲーム");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        GameBoard gameBoard = new GameBoard();
        BoardPanel boardPanel = new BoardPanel(gameBoard);

        frame.add(boardPanel, BorderLayout.CENTER);
        
        frame.pack();
        frame.setLocationRelativeTo(null); // ウィンドウを画面中央に配置
        frame.setVisible(true);
    }
}