package javax.microedition.lcdui;
public abstract class Canvas extends Displayable {
    public static final int UP=1,DOWN=6,LEFT=2,RIGHT=5,FIRE=8,GAME_A=9,GAME_B=10,GAME_C=11,GAME_D=12;
    protected Canvas(){}
    public void setFullScreenMode(boolean b){}
    public final void repaint(){Display.sporco=true;}
    public final void repaint(int x,int y,int w,int h){Display.sporco=true;}
    public final void serviceRepaints(){}
    public int getGameAction(int k){return k==-1?UP:k==-2?DOWN:k==-3?LEFT:k==-4?RIGHT:k==-5?FIRE:0;}
    protected abstract void paint(Graphics g);
    protected void pointerPressed(int x,int y){}protected void pointerDragged(int x,int y){}protected void pointerReleased(int x,int y){}
    protected void keyPressed(int k){}protected void keyReleased(int k){}protected void keyRepeated(int k){}protected void showNotify(){}protected void hideNotify(){}
}
