package app.cyberdeck;

/** Streaming failure whose kind decides what the person can do about it. */
final class StreamException extends Exception {
 enum Kind {ROUTE,PAIRING,IDENTITY,CAPTURE,DECODER,HOST}
 final Kind kind;
 /** The server answered, with the pinned certificate, that it does not know this client. */
 final boolean notPaired;
 StreamException(Kind kind,String message){this(kind,message,null,false);}
 StreamException(Kind kind,String message,Throwable cause){this(kind,message,cause,false);}
 StreamException(Kind kind,String message,Throwable cause,boolean notPaired){super(message,cause);this.kind=kind;this.notPaired=notPaired;}
}
