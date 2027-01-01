/** Al posto di Class.forName: i pezzi facoltativi che in Nightfalls OS ci sono davvero. */
final class Moduli {
    static Object nuovo(String n)throws ClassNotFoundException{if(n.equals("LuciNokia"))return new LuciNokia();if(n.equals("RadioFm"))return new RadioFm();throw new ClassNotFoundException(n);}
    static void cerca(String n)throws ClassNotFoundException{throw new ClassNotFoundException(n);}
}
