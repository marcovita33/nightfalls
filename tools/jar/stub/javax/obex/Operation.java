package javax.obex; public interface Operation extends javax.microedition.io.ContentConnection{int getResponseCode()throws java.io.IOException;void abort()throws java.io.IOException;}
