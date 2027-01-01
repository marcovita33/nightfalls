import java.io.*;
import java.util.Vector;
import javax.microedition.lcdui.*;
import javax.microedition.midlet.MIDlet;
import javax.microedition.rms.RecordStore;

/** Offline reader. Only reads resources in the installed suite and its own RMS. */
public final class Blackout extends MIDlet {
    ReaderUI ui;
    protected void startApp(){
        Display d=Display.getDisplay(this);
        if(ui==null){
            try {ui=new ReaderUI(this,d);}
            catch(Exception e){
                Alert a=new Alert("BLACKOUT","Archivio non leggibile. Ricrea il JAR dal PC.",null,AlertType.ERROR);
                a.setTimeout(Alert.FOREVER);
                d.setCurrent(a);return;
            }
        }
        d.setCurrent(ui);
    }
    protected void pauseApp(){if(ui!=null)ui.save();}
    protected void destroyApp(boolean b){if(ui!=null){ui.actions.cancelBusy();ui.save();}}
    void finish(){destroyApp(true);notifyDestroyed();}
}
final class Book {
    String[] docs, source, title, body;
    int[] parent, first, pick, target,ids;
    int used; boolean restored,storageError,assistantLast;
    boolean[] marked;
    int n, count, current, offset, scale=1;
    String[] words=new String[0];
    String query="";
    String field(DataInputStream s)throws IOException{
        int len=s.readUnsignedShort();
        if(len>12000)throw new IOException();
        byte[] a=new byte[len];s.readFully(a);return new String(a,"UTF-8");
    }
    Book()throws IOException {
        DataInputStream s=new DataInputStream(getClass().getResourceAsStream("/book.dat"));
        try{
            int d=s.readUnsignedShort(); n=s.readUnsignedShort();
            if(d<1||d>60||n<d||n>1200)throw new IOException();
            ids=new int[d];docs=new String[d];source=new String[d];first=new int[d+1];
            title=new String[n];body=new String[n];parent=new int[n];marked=new boolean[n];
            pick=new int[n];target=new int[n];int k=0;
            for(int i=0;i<d;i++){
                docs[i]=field(s);source[i]=field(s);first[i]=k;
                int t=s.readUnsignedShort();
                if(t<1||k+t>n)throw new IOException();
                for(int j=0;j<t;j++){
                    parent[k]=i;title[k]=field(s);body[k]=field(s);
                    k++;
                }
            }
            first[d]=k;if(n!=k)throw new IOException();
        }finally{s.close();}
        Personal.load(this);restore();
    }
    static String fold(String t){
        char[] a=t.toLowerCase().toCharArray();
        for(int i=0;i<a.length;i++){
            int p="àáâäèéêëìíîïòóôöùúûü".indexOf(a[i]);
            if(p>=0)a[i]="aaaaeeeeiiiioooouuuu".charAt(p);
            else if(" \n\t?!,.;:()[]-/’'\"".indexOf(a[i])>=0)a[i]=' ';
        }
        return new String(a);
    }
    static String[] tokens(String query){
        Vector v=new Vector();String q=fold(query);int p=0;
        for(int i=0;i<=q.length();i++){
            if(i==q.length()||q.charAt(i)==' '){
                if(i>p)v.addElement(q.substring(p,i));
                p=i+1;
            }
        }
        String[] result=new String[v.size()];v.copyInto(result);return result;
    }
    void list(int mode,String text){
        query=mode==3?text.trim():"";words=tokens(query);count=0;
        for(int i=0;i<n;i++){
            int at=0;
            if(mode==1 && first[parent[i]]!=i)continue;
            if(mode==2 && !marked[i])continue;
            if(mode==3){
                if(words.length==0)break;
                String b=fold(body[i]),t=fold(title[i]),d=fold(docs[parent[i]]);
                boolean ok=true;int found=-1;
                for(int w=0;w<words.length;w++){
                    int p=b.indexOf(words[w]);
                    if(p<0&&t.indexOf(words[w])<0&&d.indexOf(words[w])<0){ok=false;break;}
                    if(p>=0&&(found<0||p<found))found=p;
                }
                if(!ok)continue;
                at=found<0?0:found;
            }
            pick[count]=i;target[count]=at;count++;
        }
    }
    boolean store(){
        RecordStore s=null;
        try{
            ByteArrayOutputStream a=new ByteArrayOutputStream();
            DataOutputStream d=new DataOutputStream(a);
            d.writeShort(n);d.writeShort(current);d.writeShort(offset);d.writeByte(scale);
            for(int i=0;i<n;i++)d.writeBoolean(marked[i]);d.writeBoolean(assistantLast);
            d.flush();byte[] raw=a.toByteArray();
            s=RecordStore.openRecordStore("reading",true);
            if(s.getNumRecords()==0)s.addRecord(raw,0,raw.length);
            else s.setRecord(1,raw,0,raw.length);
            return true;
        }catch(Exception e){return false;}finally{try{if(s!=null)s.closeRecordStore();}catch(Exception e){}}
    }
    void restore(){
        RecordStore s=null;
        try{
            s=RecordStore.openRecordStore("reading",false);
            DataInputStream d=new DataInputStream(new ByteArrayInputStream(s.getRecord(1)));
            if(n!=d.readUnsignedShort())return;
            int c=d.readUnsignedShort(),o=d.readUnsignedShort(),x=d.readUnsignedByte();
            if(c<n&&o<=body[c].length()&&x<3){current=c;offset=o;scale=x;restored=true;}
            for(int i=0;i<n;i++)marked[i]=d.readBoolean();assistantLast=d.readBoolean();
        }catch(Exception e){}finally{try{if(s!=null)s.closeRecordStore();}catch(Exception e){}}
    }
}
final class ReaderUI extends Canvas implements CommandListener {
    static final int PAPER=0xE2E9E6, DIM=0xA8B5B1, GREEN=0xC0FA45, BG=0x0C1111,
        PANEL=0x17201F, EDGE=0x36443D, INK=0x10160E, SUN=0xFFCA77;
    final Blackout app; final Display display; Book b; Actions actions;Reply reply;int refOffset;
    Font tiny=Font.getFont(0,Font.STYLE_PLAIN,Font.SIZE_SMALL);
    Font label=Font.getFont(0,Font.STYLE_BOLD,Font.SIZE_SMALL);
    Font heading=Font.getFont(0,Font.STYLE_BOLD,Font.SIZE_MEDIUM);
    Font text;
    TextBox input;
    Command go=new Command("Cerca",Command.OK,1),cancel=new Command("Annulla",Command.BACK,2);
    int mode=0,from=1,skip=0,W,H,top,bottom,tab,rows,rh,lineH,per,page,pages;
    int[] begin,end;
    int lines;
    String raw,headingText;
    int sx,sy;
    boolean volatileStore;
    ReaderUI(Blackout owner,Display d)throws IOException{
        app=owner;display=d;b=new Book();
        setFullScreenMode(true);actions=new Actions(this);layout();
        if(!b.restored||b.assistantLast)answer(new Reply("Assistente tascabile",
            "Tocca Genera e prova\n«Il GPS non prende in casa»\n«Messaggio ritardo 15 minuti»\n«Racconto sulla radio»\n\nCon Chiedi puoi cercare nei tuoi testi, fare calcoli o salvare una nota.",
            "N1 · Offline"));
    }
    static String cat(String a,String c){return new StringBuffer(a).append(c).toString();}
    static String num(int x){return Integer.toString(x);}
    static String frac(int x,int y){return new StringBuffer().append(x).append('/').append(y).toString();}
    String cut(String s,Font f,int w){
        if(f.stringWidth(s)<=w)return s;
        int n=s.length(),m=w-f.stringWidth("...");
        while(n>0&&f.substringWidth(s,0,n)>m)n--;
        return cat(s.substring(0,n),"...");
    }
    synchronized void layout(){
        W=getWidth();H=getHeight();
        top=Math.max(42,label.getHeight()+20);
        bottom=H-Math.max(49,heading.getHeight()+20);
        tab=top+Math.max(42,label.getHeight()+16);
        rh=Math.max(66,heading.getHeight()+tiny.getHeight()*2+19);
        rows=Math.max(1,(bottom-tab-7)/rh);
        text=Font.getFont(0,Font.STYLE_PLAIN,b.scale==1?Font.SIZE_MEDIUM:(b.scale==2?Font.SIZE_LARGE:Font.SIZE_SMALL));
        lineH=text.getHeight()+Math.max(3,text.getHeight()/5);
        per=Math.max(1,(bottom-top-2*tiny.getHeight()-heading.getHeight()-54)/lineH);
        wrap();
    }
    int next(int start,int width){
        int n=raw.length(),i=start,space=-1,sz=0;
        while(i<n&&raw.charAt(i)!='\n'){
            char c=raw.charAt(i);
            sz+=text.charWidth(c);
            if(sz>width&&i>start)break;
            if(c==' ')space=i;
            i++;
        }
        if(i<n&&raw.charAt(i)!='\n'&&space>=start&&raw.charAt(i)!=' ')return space;
        return i;
    }
    synchronized void wrap(){
        int k=b.current;
        headingText=mode==4?reply.title:b.title[k];
        raw=mode==4?(label.stringWidth(reply.source)>W-76?cat(cat(reply.body,"\n\n"),reply.source):reply.body):cat(cat(b.body[k],"\n\n"),b.source[b.parent[k]]);
        begin=new int[raw.length()+1];end=new int[raw.length()+1];lines=0;
        int i=0,show=0;
        while(i<raw.length()){
            int j=next(i,Math.max(8,W-34));
            if(i<=(mode==4?refOffset:b.offset))show=lines;
            begin[lines]=i;end[lines]=j;lines++;
            i=j;
            if(i<raw.length()&&(raw.charAt(i)==' '||raw.charAt(i)=='\n'))i++;
        }
        pages=Math.max(1,(lines+per-1)/per);page=Math.min(pages-1,show/per);
    }
    void position(){if(mode==4){refOffset=begin[page*per];return;}b.offset=Math.min(b.body[b.current].length(),begin[page*per]);}
    void save(){position();b.assistantLast=mode==4;volatileStore=!b.store();}
    protected void sizeChanged(int w,int h){if(b!=null&&begin!=null){position();layout();}}
    synchronized void answer(Reply r){reply=r;mode=4;refOffset=0;wrap();repaint();}
    synchronized void open(int idx,int at){
        b.current=idx;b.offset=at;mode=0;wrap();repaint();
    }
    synchronized void showList(int what,boolean reset){
        if(reset)skip=0;
        mode=what;from=what;b.list(what,b.query);wrap();
        if(skip>=b.count)skip=b.count>0?((b.count-1)/rows)*rows:0;
        repaint();
    }
    void search(){
        input=new TextBox("Cerca in tutti i testi",b.query,70,TextField.ANY|TextField.NON_PREDICTIVE);
        input.addCommand(go);input.addCommand(cancel);input.setCommandListener(this);
        display.setCurrent(input);
    }
    public void commandAction(Command c,Displayable s){
        if(c==go){
            b.query=input.getString().trim();
            showList(b.query.length()>0?3:1,true);
        }
        input=null;display.setCurrent(this);repaint();
    }
    void rect(Graphics g,int col,int x,int y,int w,int h){
        g.setColor(col);g.fillRect(x,y,w,h);
    }
    void at(Graphics g,String t,Font f,int c,int x,int y){
        g.setColor(c);g.setFont(f);g.drawString(t,x,y,Graphics.TOP|Graphics.LEFT);
    }
    void center(Graphics g,String t,Font f,int c,int x,int y,int w,int h){
        t=cut(t,f,w-6);at(g,t,f,c,x+(w-f.stringWidth(t))/2,y+(h-f.getHeight())/2);
    }
    void highlight(Graphics g,String s,Font f,int col,int x,int y){
        at(g,s,f,col,x,y);if(b.words.length==0)return;
        String t=Book.fold(s);
        for(int j=0;j<b.words.length;j++){
            String a=b.words[j];int z=0;
            while((z=t.indexOf(a,z))>=0){
                int dx=x+f.substringWidth(s,0,z);
                int w=f.substringWidth(s,z,a.length());
                rect(g,GREEN,dx,y,w,f.getHeight());at(g,s.substring(z,z+a.length()),f,INK,dx,y);
                z+=a.length();
            }
        }
    }
    void chevron(Graphics g,int x,int y,int dir,int c){
        g.setColor(c);
        for(int i=0;i<3;i++){g.drawLine(x+i-dir*5,y-9,x+i+dir*4,y);g.drawLine(x+i-dir*5,y+9,x+i+dir*4,y);}
    }
    void header(Graphics g){
        rect(g,PANEL,0,0,W,top);
        if(mode==0){
            center(g,from==3?"< Esiti":"< Indice",label,GREEN,0,0,W*3/10,top);
        }else center(g,"< Leggi",label,GREEN,0,0,W*3/10,top);
        center(g,"Menu",label,PAPER,W*3/10,0,W*4/10,top);
        rect(g,GREEN,W*7/10,0,W-W*7/10,top);
        center(g,mode==0?"Chiedi":"Cerca",label,INK,W*7/10,0,W-W*7/10,top);
    }
    void contents(Graphics g){
        int k=b.current,d=b.parent[k],y=top+13;
        String counter=frac(k-b.first[d]+1,b.first[d+1]-b.first[d]);
        at(g,cut(b.docs[d],label,W-label.stringWidth(counter)-44),label,GREEN,15,y);
        at(g,counter,tiny,DIM,W-15-tiny.stringWidth(counter),y);
        y+=Math.max(tiny.getHeight(),label.getHeight())+7;
        highlight(g,cut(headingText,heading,W-28),heading,PAPER,14,y);
        y+=heading.getHeight()+11;
        for(int i=page*per;i<lines&&i<(page+1)*per;i++){
            String s=raw.substring(begin[i],end[i]);
            if(begin[i]>b.body[k].length())at(g,s,text,DIM,15,y);
            else highlight(g,s,text,PAPER,15,y);
            y+=lineH;
        }
        int p=bottom-tiny.getHeight()-9;
        at(g,volatileStore?"Solo sessione":cat("Pagina ",frac(page+1,pages)),tiny,volatileStore?SUN:DIM,15,p);
        if(b.marked[k])at(g,"Salvato",tiny,GREEN,W-15-tiny.stringWidth("Salvato"),p);
        rect(g,EDGE,0,bottom-4,W,4);rect(g,GREEN,0,bottom-4,((k-b.first[d])*W+(page+1)*W/pages)/(b.first[d+1]-b.first[d]),4);
        rect(g,PANEL,0,bottom,W,H-bottom);
        int a=W/4,m=(H+bottom)/2;
        for(int t=1;t<=3;t++)rect(g,EDGE,t*a,bottom,1,H-bottom);
        chevron(g,a/2,m,-1,k>0||page>0?GREEN:EDGE);
        center(g,"Aa",heading,PAPER,a,bottom,a,H-bottom);
        int x=a*2+a/2;
        g.setColor(b.marked[k]?GREEN:PAPER);
        if(b.marked[k])g.fillRect(x-7,m-10,15,16);
        for(int i=0;i<2;i++){
            g.drawLine(x-8+i,m-10,x+8-i,m-10);
            g.drawLine(x-8+i,m-10,x-8+i,m+10);
            g.drawLine(x+8-i,m-10,x+8-i,m+10);
            g.drawLine(x-8+i,m+10,x,m+5-i);
            g.drawLine(x+8-i,m+10,x,m+5-i);
        }
        chevron(g,W-a/2,m,1,k+1<b.n||page+1<pages?GREEN:EDGE);
    }
    void collection(Graphics g){
        int w=W/2;
        if(mode==3){
            at(g,cut(cat("Ricerca   ",b.query),label,W-76),label,GREEN,13,top+(tab-top-label.getHeight())/2);
            center(g,"X",heading,PAPER,W-54,top,54,tab-top);
        }else{
            center(g,"Documenti",label,mode==1?GREEN:DIM,0,top,w,tab-top);
            center(g,"Salvati",label,mode==2?GREEN:DIM,w,top,w,tab-top);
            rect(g,GREEN,mode==1?0:w,tab-3,w,3);
        }
        if(b.count==0){
            center(g,mode==2?"Nessun segnalibro":"Nessun risultato",heading,PAPER,0,tab+40,W,42);
            center(g,mode==2?"Salva una sezione mentre leggi.":"Prova con una sola parola.",tiny,DIM,0,tab+85,W,40);
        }
        for(int i=0;i<rows&&i+skip<b.count;i++){
            int line=skip+i,id=b.pick[line],d=b.parent[id],y=tab+rh*i+5;
            if(d==b.parent[b.current]&&(mode==1||id==b.current))rect(g,PANEL,0,y,W,rh-1);
            String h=b.docs[d];int max=W-45;
            at(g,cut(h,label,max),label,GREEN,14,y+6);
            int y2=y+label.getHeight()+8;
            highlight(g,cut(b.title[id],heading,max),heading,PAPER,14,y2);
            int start=Math.max(0,b.target[line]-7);
            if(start>0){int next=b.body[id].indexOf(' ',start);start=next>=start&&next<b.target[line]?next+1:b.target[line];}
            String s=b.body[id].substring(start,Math.min(start+70,b.body[id].length())).replace('\n',' ');
            highlight(g,cut(s,tiny,max),tiny,DIM,14,y2+heading.getHeight()+2);
            rect(g,EDGE,0,y+rh-1,W,1);chevron(g,W-19,y+rh/2,1,DIM);
        }
        rect(g,PANEL,0,bottom,W,H-bottom);
        center(g,"+ File",label,PAPER,0,bottom,W/4,H-bottom);
        chevron(g,3*W/8,(bottom+H)/2,-1,skip>0?GREEN:EDGE);
        String n=b.count==0?"0":cat(cat(num(skip+1),"-"),frac(Math.min(skip+rows,b.count),b.count));
        center(g,n,tiny,DIM,W*9/20,bottom,W*7/20,H-bottom);
        chevron(g,7*W/8,(bottom+H)/2,1,skip+rows<b.count?GREEN:EDGE);
    }
    void assistant(Graphics g){
        rect(g,PANEL,0,0,W,top);
        center(g,"Menu",label,GREEN,0,0,W/4,top);
        center(g,"BLACKOUT N1",label,PAPER,W/4,0,W/2,top);
        center(g,"Indice",label,GREEN,3*W/4,0,W/4,top);
        int y=top+12;
        String pg=frac(page+1,pages);
        int accent=reply.generated?SUN:GREEN;rect(g,accent,15,y+(label.getHeight()-8)/2,8,8);
        at(g,cut(reply.source,label,W-52-tiny.stringWidth(pg)),label,accent,31,y);
        if(pages>1)at(g,pg,tiny,DIM,W-15-tiny.stringWidth(pg),y);
        y+=label.getHeight()+6;
        at(g,cut(headingText,heading,W-27),heading,PAPER,14,y);
        y+=heading.getHeight()+13;
        for(int i=page*per;i<lines&&i<(page+1)*per;i++){
            boolean credit=begin[i]>=reply.body.length();
            at(g,raw.substring(begin[i],end[i]),text,credit?DIM:PAPER,15,y);y+=lineH;
        }
        rect(g,EDGE,0,bottom-4,W,4);
        rect(g,GREEN,0,bottom-4,W*(page+1)/pages,4);
        rect(g,PANEL,0,bottom,W,H-bottom);
        int m=(bottom+H)/2;
        if(pages>1){chevron(g,W/14,m,-1,page>0?GREEN:EDGE);chevron(g,3*W/14,m,1,page+1<pages?GREEN:EDGE);}
        else center(g,"Aa",heading,PAPER,0,bottom,W*2/7,H-bottom);
        rect(g,EDGE,W*2/7,bottom,1,H-bottom);
        if(reply.generated){
            String t=reply.meter;
            at(g,cut(t,tiny,W-30),tiny,DIM,15,bottom-tiny.getHeight()-9);
        }
        boolean alt=reply.generated&&actions.net.lastMode!=2;
        center(g,reply.doc>=0?"Fonte":(alt?"Variante":"Genera"),label,reply.doc>=0?PAPER:SUN,W*2/7,bottom,W*2/7,H-bottom);
        rect(g,GREEN,W*4/7,bottom,W-W*4/7,H-bottom);
        center(g,alt?"Modifica":(reply.archive==null?"Chiedi":"Archivio"),heading,INK,W*4/7,bottom,W-W*4/7,H-bottom);
    }
    void working(Graphics g){
        N1 m=actions.net;
        rect(g,PANEL,0,0,W,top);center(g,"BLACKOUT N1",label,PAPER,0,0,W,top);
        String status=m.stop?"Interruzione":(m.need==0?"Avvio di N1":(m.read<m.need?"Lettura della domanda":"Generazione in corso"));
        int y=top+14;
        at(g,status,label,SUN,15,y);y+=label.getHeight()+12;
        String t=m.live;
        int i=0;
        while(i<t.length()&&y+lineH<bottom-tiny.getHeight()-8){
            int k=i,space=-1,width=0;
            while(k<t.length()){
                char c=t.charAt(k);width+=text.charWidth(c);
                if(width>W-32&&k>i)break;
                if(c==' ')space=k;k++;
            }
            if(k<t.length()&&space>i)k=space;
            at(g,t.substring(i,k),text,PAPER,15,y);y+=lineH;i=k;
            while(i<t.length()&&t.charAt(i)==' ')i++;
        }
        if(m.made>0)at(g,cat(num(m.made)," token"),tiny,DIM,15,bottom-tiny.getHeight()-9);
        rect(g,PANEL,0,bottom,W,H-bottom);center(g,"Annulla",label,SUN,0,bottom,W,H-bottom);
    }
    protected synchronized void paint(Graphics g){
        if(getWidth()!=W||getHeight()!=H)layout();
        rect(g,BG,0,0,W,H);
        if(actions!=null&&actions.busy){
            if(actions.job==8){working(g);return;}
            center(g,"BLACKOUT",heading,GREEN,0,H/2-48,W,45);
            center(g,actions.job==6?"Attesa GPS · fino a 2 minuti":"Un attimo...",tiny,DIM,0,H/2,W,40);
            if(actions.job==6){
                rect(g,PANEL,0,bottom,W,H-bottom);center(g,"Annulla",label,GREEN,0,bottom,W,H-bottom);
            }return;
        }
        if(mode==4){assistant(g);return;}header(g);if(mode==0)contents(g);else collection(g);
    }
    synchronized void step(int dir){
        if(mode==4){page=Math.max(0,Math.min(pages-1,page+dir));position();repaint();return;}
        if(mode!=0){
            int next=skip+dir*rows;if(next>=0&&next<b.count)skip=next;
        }else if(page+dir>=0 && page+dir<pages)page+=dir;
        else if(b.current+dir>=0&&b.current+dir<b.n){
            open(b.current+dir,0);if(dir<0)page=pages-1;
        }
        if(mode==0)position();
        repaint();
    }
    void tap(int x,int y){
        if(actions.busy)return;
        if(mode==4){
            if(y<top){
                if(x>W*2/3)showList(1,true);else actions.menu();
            }else if(y>=bottom){
                if(x<2*W/7){if(pages==1){b.scale=(b.scale+1)%3;layout();repaint();}else step(x<W/7?-1:1);}
                else if(x<4*W/7){
                    if(reply.doc>=0){b.words=new String[0];b.query="";from=1;skip=0;open(reply.doc,reply.at);}
                    else if(reply.generated&&actions.net.lastMode!=2)actions.again();
                    else actions.ai();
                }else if(reply.archive!=null)actions.start(1,reply.archive);
                else if(reply.generated&&actions.net.lastMode!=2){
                    actions.editor(true);actions.note.setString(reply.body);
                }
                else actions.editor(false);
            }
            return;
        }
        if(y<top){
            if(x<W*3/10){
                if(mode==0)showList(from,false);
                else {mode=0;repaint();}
            }else if(x>=W*7/10){if(mode==0)actions.editor(false);else search();}else actions.menu();
            return;
        }
        if(mode!=0){
            if(y>=bottom){
                if(x<W/4)actions.action(5);
                else if(x<W/2)step(-1);else if(x>W*3/4)step(1);
            }else if(y<tab){
                if(mode==3){if(x>W-60)showList(1,true);else search();}
                else showList(x<W/2?1:2,true);
            }else{
                int i=(y-tab-5)/rh;
                if(i>=0&&i<rows&&i+skip<b.count)open(b.pick[i+skip],b.target[i+skip]);
            }
        }else if(y>=bottom){
            if(x<W/4)step(-1);else if(x<W/2){
                position();b.scale=(b.scale+1)%3;layout();repaint();
            }else if(x<3*W/4){
                b.marked[b.current]=!b.marked[b.current];save();repaint();
            }else step(1);
        }
    }
    protected void pointerPressed(int x,int y){sx=x;sy=y;}
    protected void pointerReleased(int x,int y){
        int dx=x-sx,dy=y-sy;
        if(actions.busy){if(y>=bottom)actions.cancelBusy();return;}
        if(Math.max(Math.abs(dx),Math.abs(dy))>=40){step((Math.abs(dx)>Math.abs(dy)?dx:dy)<0?1:-1);return;}
        tap(x,y);
    }
    protected void keyPressed(int key){
        if(actions.busy){actions.cancelBusy();return;}
        if(key==KEY_NUM4||key==-3||key==-1)step(-1);
        else if(key==KEY_NUM6||key==-4||key==-2)step(1);
        else if(key==KEY_NUM5||key==-5)search();
        else if(key==-6)tap(10,8);
        else if(key==-7){actions.menu();}
    }
}
