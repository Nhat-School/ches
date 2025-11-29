package piece;

import main.GamePanel;
import main.Type;

public class King extends Piece {
   public King(int color, int col, int row) {
      super(color, col, row);
      type=Type.KING;
      if (color == GamePanel.WHITE) {
         image = getImage("/piece/WHITE_KING");
      } else {
         image = getImage("/piece/BLACK_KING");
      }
   }

   public boolean canMove(int targetCol, int targetRow) {
      if (isWithinBoard(targetCol, targetRow)) {
         if (Math.abs(targetCol - preCol) + Math.abs(targetRow - preRow) == 1
               || Math.abs(targetCol - preCol) * Math.abs(targetRow - preRow) == 1) {
            if (isValidSquare(targetCol, targetRow))
               return true;
         }
         if (moved == false) {
            if (targetCol == preCol + 2 && targetRow == preRow && !pieceIsOnStraightLine(targetCol, targetRow)) {
               for (Piece p : GamePanel.simPieces) {
                  if (p.col == preCol + 3 && p.row == targetRow && !p.moved) {
                     GamePanel.castlingP = p;
                     return true;
                  }
               }
            }
            if (targetCol == preCol - 2 && targetRow == preRow && !pieceIsOnStraightLine(targetCol, targetRow)) {
               Piece P[] = new Piece[2];
               for (Piece p : GamePanel.simPieces) {
                  if (p.col == preCol - 3 && p.row == targetRow) {
                     P[0] = p;
                  }
                  if (p.col == preCol - 4 && p.row == targetRow) {
                     P[1] = p;
                  }
                  if (P[0] == null && P[1] != null && !P[1].moved) {
                     GamePanel.castlingP = P[1];
                     return true;
                  }
               }
            }
         }

      }
      return false;
   }
}
