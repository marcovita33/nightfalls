package javax.obex; public interface HeaderSet{int NAME=1,TYPE=0x42,LENGTH=0xC3;void setHeader(int i,Object v);int getResponseCode()throws java.io.IOException;}
