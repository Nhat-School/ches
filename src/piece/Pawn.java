package piece;

import main.GamePanel;
import main.Type;

public class Pawn extends Piece {
   public Pawn(int color, int col, int row) {
      super(color, col, row);
      type = Type.PAWN;
      if (color == GamePanel.WHITE) {
         image = getImage("/piece/WHITE_PAWN");
      } else {
         image = getImage("/piece/BLACK_PAWN");
      }
   }

   public boolean canMove(int targetCol, int targetRow) {
      if (isWithinBoard(targetCol, targetRow) && !isSameSquare(targetCol, targetRow)) {
         int moveValue;
         if (color == GamePanel.WHITE) {
            moveValue = -1;
         } else {
            moveValue = 1;
         }
         hittingP = getHittingP(targetCol, targetRow);
         if (targetCol == preCol && targetRow == preRow + moveValue && hittingP == null) {
            return true;
         }
         if (targetCol == preCol && targetRow == preRow + moveValue * 2 && hittingP == null && !moved) {
            hittingP = getHittingP(preCol, preRow + moveValue);
            if (hittingP == null) {

               return true;
            }
         }
         if (Math.abs(targetCol - preCol) == 1 && preRow + moveValue == targetRow && hittingP != null
               && hittingP.color != color) {
            return true;
         }
         if (Math.abs(targetCol - preCol) == 1 && targetRow == preRow + moveValue) {
            for (Piece p : GamePanel.simPieces) {
               if (p.col == targetCol && p.row == preRow && p.twoStepped == true) {
                  hittingP = p;
                  return true;
               }
            }
         }
      }
      return false;
   }
}
