package javax.microedition.lcdui;
public class AlertType{public static final AlertType INFO=new AlertType(),WARNING=INFO,ERROR=INFO,ALARM=INFO,CONFIRMATION=INFO;public boolean playSound(Display d){javax.microedition.sistema.Nativo.nota(76,120);return true;}}
