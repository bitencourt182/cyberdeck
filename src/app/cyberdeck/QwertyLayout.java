package app.cyberdeck;

final class QwertyLayout {
 private QwertyLayout(){}
 static String[] letters(boolean upper){return upper?new String[]{"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"}:new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};}
 static String[] symbols(){return new String[]{"1234567890","@#$%&-+()","/\\:;!?="};}
 static String[] moreSymbols(){return new String[]{"~`^_{}[]<>\"","|*ºªáéíóú","àãõâêç'"};}
}
