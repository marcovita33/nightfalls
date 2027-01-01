import java.util.Vector;
import javax.microedition.lcdui.*;
import javax.microedition.rms.*;
import java.io.*;

/** Native editors use the Symbian keyboard. Long reads run off the UI thread. */
final class Actions implements CommandListener,Runnable {
    final ReaderUI u;
    final Brain brain;
    final N1 net;
    TextBox draft;
    int netMode;
    int[] menuIds={0,11,12,13,1,2,3,4,5,6,7,8,9,10};
    Command gen=new Command("Genera",Command.OK,1);
    void ai(){
        draft=new TextBox("N1 · GPS, messaggio, racconto","",140,TextField.ANY);
        draft.addCommand(gen);draft.addCommand(back);draft.setCommandListener(this);u.display.setCurrent(draft);
    }
    void generate(String text){
        netMode=N1.choose(text);net.stop=false;net.live="";net.read=0;net.need=0;net.made=0;
        start(8,text);
    }
    void again(){if(net.last.length()>0)generate(net.last);else ai();}
    void cancelBusy(){if(job==8)net.stop=true;else if(job==6)cancelGPS();}

    List menu,files;
    Command back=new Command("Indietro",Command.BACK,1),ok=new Command("Chiedi",Command.OK,1),
        save=new Command("Salva",Command.OK,1),remove=new Command("Rimuovi",Command.OK,1),
        up=new Command("Risali",Command.SCREEN,1),pick=new Command("Apri",Command.OK,1);
    Command here=new Command("Salva qui",Command.SCREEN,1);
    boolean writing;int exportDoc;String exported;
    TextBox question,note;Alert confirm;
    String folder="",work="",name="",err;
    Vector listed;
    int job,removeDoc;
    volatile Geo geo;
    void cancelGPS(){Geo g=geo;if(g!=null)g.stop();}
    volatile boolean busy;
    Reply output;
    Actions(ReaderUI r){
        u=r;brain=new Brain(u.b);net=new N1(r);
    }
    void menu(){
        menu=new List("BLACKOUT N1  /  Offline",List.IMPLICIT);
        String[] items={"Chiedi all’archivio","Genera con N1","Stato di N1","Salva ultimo testo generato","Leggi i documenti","Cerca nei testi","Segnalibri","Scrivi una nota","Importa TXT, MD o CSV","Esporta testo in TXT","Leggi posizione GPS","Guida all’assistente","Rimuovi copia locale","Esci"};
        for(int i=0;i<items.length;i++)menu.append(items[i],null);
        menu.addCommand(back);menu.setCommandListener(this);u.display.setCurrent(menu);
    }
    void editor(boolean isNote){
        TextBox box=new TextBox(isNote?"Nuova nota":"Chiedi a BLACKOUT","",isNote?1500:230,TextField.ANY);
        if(isNote)note=box;else question=box;
        box.addCommand(isNote?save:ok);box.addCommand(back);box.setCommandListener(this);u.display.setCurrent(box);
    }
    void alert(String s){
        Alert a=new Alert("BLACKOUT",s,null,AlertType.INFO);a.setTimeout(Alert.FOREVER);
        u.display.setCurrent(a,u);
    }
    void action(int n){
        if(n==11){ai();return;}
        if(n==12){u.display.setCurrent(u);u.answer(net.info());return;}
        if(n==13){
            if(net.saved.length()==0){alert("Genera prima un testo con N1.");return;}
            start(4,ReaderUI.cat("Bozza N1 · ",net.saved));return;
        }
        if(n==6){
            if(u.mode!=0&&(u.mode!=4||u.reply.doc<0)){alert("Apri prima il testo o la nota da esportare.");return;}
            exportDoc=u.mode==4?u.b.parent[u.reply.doc]:u.b.parent[u.b.current];
            folder="";writing=true;start(2,"");return;
        }
        if(n==7){start(6,"dove sono");return;}
        if(n==0){editor(false);return;}
        if(n==2){u.search();return;}
        if(n==4){editor(true);return;}
        if(n==5){writing=false;folder="";start(2,"");return;}
        if(n==9){
            removeDoc=u.mode==4&&u.reply.doc>=0?u.b.parent[u.reply.doc]:u.b.parent[u.b.current];
            if((u.mode==4&&u.reply.doc<0)||u.b.ids[removeDoc]==0){
                alert("Prima apri la nota o il testo importato che vuoi rimuovere. Le guide incluse restano disponibili.");return;
            }
            confirm=new Alert("Rimuovere la copia?",ReaderUI.cat("L’operazione rimuove il testo dall’app. Le note senza copia esterna andranno perse. Confermi? ",u.b.docs[removeDoc]),null,AlertType.CONFIRMATION);
            confirm.setTimeout(Alert.FOREVER);confirm.addCommand(remove);confirm.addCommand(back);confirm.setCommandListener(this);
            u.display.setCurrent(confirm);return;
        }
        if(n==10){u.app.finish();return;}
        u.display.setCurrent(u);
        if(n==8)u.answer(brain.info());
        if(n==1||n==3)u.showList(n==1?1:2,true);
    }
    void fileList(){
        files=new List(folder.length()==0?"Scegli memoria":folder,List.IMPLICIT);
        if(writing&&folder.length()>0){
            files.append("Salva qui in TXT",null);
            files.addCommand(here);
        }
        for(int i=0;i<listed.size();i++){
            String item=(String)listed.elementAt(i);
            if(!writing||item.endsWith("/"))files.append(item,null);
        }
        if(files.size()>0)files.setSelectCommand(pick);
        if(folder.length()>0)files.addCommand(up);
        files.addCommand(back);files.setCommandListener(this);
        if(files.size()==0){
            Alert a=new Alert("Importa","Nessun file TXT, MD o CSV in questa cartella.",null,AlertType.INFO);
            a.setTimeout(3000);u.display.setCurrent(a,files);
        }else u.display.setCurrent(files);
    }
    public void commandAction(Command c,Displayable s){
        if(busy)return;
        if(c==back){u.display.setCurrent(u);return;}
        if(s==menu){int i=menu.getSelectedIndex();if(i>=0)action(menuIds[i]);return;}
        if(s==draft){
            String str=draft.getString().trim();draft=null;
            if(str.length()==0){u.display.setCurrent(u);return;}
            generate(str);return;
        }
        if(s==confirm&&c==remove){start(5,"");return;}
        if(s==files){
            if(c==up){int i=folder.lastIndexOf('/',folder.length()-2);folder=folder.substring(0,i+1);start(2,"");return;}
            if(writing&&folder.length()>0&&(c==here||files.getSelectedIndex()==0)){start(7,folder);return;}
            if(files.getSelectedIndex()<0)return;
            name=files.getString(files.getSelectedIndex());
            if(name.endsWith("/")){folder=ReaderUI.cat(folder,name);start(2,"");return;}
            start(3,ReaderUI.cat(folder,name));return;
        }
        if(s==question||s==note){
            String str=((TextBox)s).getString().trim();
            if(str.length()==0){u.display.setCurrent(u);return;}
            if(s==note){start(4,str);return;}
            String lower=str.toLowerCase();
            if(N1.asksAI(lower)){generate(str);return;}
            if(lower.startsWith("ricorda che ")&&str.length()>12){start(4,str.substring(12));return;}
            if(lower.equals("dove sono")||lower.equals("dove sono?")||lower.equals("posizione gps")||
                lower.startsWith("salva qui ")||lower.startsWith("distanza da ")){start(6,str);return;}
            start(1,str);
        }
    }
    void start(int n,String text){
        if(busy)return;
        job=n;work=text;busy=true;err=null;output=null;
        u.display.setCurrent(u);u.repaint();
        new Thread(this).start();
    }
    public void run(){
        try{
            if(job==8){
                output=net.generate(work,netMode);
                if(output!=null&&netMode==2){
                    String original=N1.strip(work,netMode);
                    if(original.length()>0)output.archive=original;
                }
            }
            if(job==7)exported=Files.export(u.b,exportDoc,work);
            if(job==6){geo=new Geo();output=geo.go(u.b,work);}
            if(job==1)output=brain.answer(work);
            if(job==2)listed=Files.scan(folder);
            if(job==3)Personal.add(u.b,name,Files.read(work),false);
            if(job==4)Personal.add(u.b,work.substring(0,Math.min(49,work.length())),work,true);
            if(job==5){
                Book old=u.b;
                Personal.drop(old,removeDoc);
                Book fresh=new Book();
                for(int d=0;d<old.docs.length;d++){
                    if(d==removeDoc)continue;
                    int newDoc=d-(d>removeDoc?1:0);
                    if(newDoc>=fresh.docs.length)continue;
                    for(int i=0;i<fresh.first[newDoc+1]-fresh.first[newDoc] && i<old.first[d+1]-old.first[d];i++)
                        fresh.marked[fresh.first[newDoc]+i]=old.marked[old.first[d]+i];
                }
                fresh.scale=old.scale;u.b=fresh;brain.b=fresh;
            }
        }catch(SecurityException ex){err=job==7?"Permesso di scrittura negato. Scegli una cartella accessibile.":job==6?"Accesso alla posizione non consentito.":"Permesso negato. Per importare serve l’accesso in lettura al file scelto.";}
        catch(RecordStoreFullException ex){err="Memoria dell’app piena. Prova un file più piccolo.";}
        catch(IOException ex){err=ex.getMessage();if(err==null||err.length()==0)err="Lettura non riuscita. Prova una cartella diversa.";}
        catch(OutOfMemoryError ex){err="Memoria temporanea insufficiente. Riapri l’app e prova un testo più breve.";}
        catch(Throwable ex){err="Operazione non riuscita. Verifica la cartella e lo spazio disponibile nell’app.";}
        u.display.callSerially(new Finish(this));
    }
    void done(){
        busy=false;
        if(job==8){
            if(net.stop){u.repaint();return;}
            if(err!=null||output==null){net.model=null;alert("N1 non disponibile. Riapri l’app e prova una frase breve. L’archivio resta utilizzabile.");return;}
            u.answer(output);return;
        }
        if(job==6){
            boolean cancelled=geo!=null&&geo.cancelled;geo=null;
            if(cancelled){u.repaint();return;}
            if(err!=null||output==null){alert("Posizione non disponibile. Controlla il permesso di localizzazione e il GPS integrato, poi riprova all’aperto.");return;}
            if(output.doc>=0){u.b.store();}
            u.answer(output);return;
        }
        if(err!=null){alert(err);u.repaint();return;}
        if(job==7){alert(ReaderUI.cat("Salvato in ",exported));return;}
        if(job==1){
            if(output.doc>=0&&u.b.title[output.doc].equals("Nota personale")){
                output.title="Dalla memoria";output.source="Nota personale";
            }
            u.answer(output);return;
        }
        if(job==2){fileList();u.repaint();return;}
        if(job>=3){
            u.from=1;u.b.words=new String[0];u.skip=0;u.b.query="";u.reply=null;
            int dest=job==5?0:u.b.first[u.b.docs.length-1];u.open(dest,0);u.save();
            if(job==4){
                Reply r=new Reply("Nota salvata",work,"Memoria personale");r.doc=dest;u.answer(r);
            }
            if(job==5)alert("Copia rimossa dall’archivio.");
        }
    }
}
final class Finish implements Runnable{
    Actions a; Finish(Actions x){a=x;} public void run(){a.done();}
}
