package javax.microedition.lcdui;
public class Command{public static final int SCREEN=1,BACK=2,CANCEL=3,OK=4,HELP=5,STOP=6,EXIT=7,ITEM=8;private final int t;public Command(String s,int k,int p){t=k;}public int getCommandType(){return t;}}
