import java.io.*;
/** Optional independent check. Run from the kit root on a JDK, never bundled in the MIDlet. */
public class Confronto {
    public static void main(String[] args) throws Exception {
        Transformer m=new Transformer();
        int same=0,total=0;
        try(BufferedReader f=new BufferedReader(new InputStreamReader(new FileInputStream(args[0]),"UTF-8"))){
            for(String line;(line=f.readLine())!=null;){
                String[] row=line.split("\t");
                int step=0;
                m.forward(2,step++,false);
                for(String w:row[0].split(" "))m.forward(m.id(w),step++,false);
                m.forward(5,step++,true);
                StringBuilder ids=new StringBuilder();
                for(int k=0;k<43;k++){
                    int id=m.next(2,false,k);
                    if(id==6)break;
                    if(k>0)ids.append(' ');
                    ids.append(id);
                    m.forward(id,step++,true);
                }
                total++;
                if(row[1].equals(ids.toString()))same++;else System.out.println("Sequenza diversa per "+row[0]);
            }
        }
        System.out.println("Sequenze uguali "+same+" / "+total);
        if(same!=total||total!=22||m.params!=164096)throw new AssertionError();
    }
}
