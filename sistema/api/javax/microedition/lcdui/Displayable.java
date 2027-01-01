package javax.microedition.lcdui;
public abstract class Displayable{public int getWidth(){return Display.W;}public int getHeight(){return Display.H;}public boolean isShown(){return Display.unico.getCurrent()==this;}public void addCommand(Command c){}public void removeCommand(Command c){}public void setCommandListener(CommandListener l){}protected void sizeChanged(int w,int h){}}
