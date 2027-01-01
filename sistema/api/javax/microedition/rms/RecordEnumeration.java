package javax.microedition.rms;
public interface RecordEnumeration{boolean hasNextElement();int nextRecordId()throws InvalidRecordIDException;byte[] nextRecord()throws RecordStoreException;int numRecords();void destroy();}
