import java.util.ArrayList;
import java.util.List;

/** Lee scripts locales incluyendo DELIMITER, cadenas y comentarios de MySQL. */
public final class ScriptSQL {
    private ScriptSQL() { }
    public static List<String> separar(String texto) {
        List<String> sentencias = new ArrayList<>();
        String delimitador = ";";
        StringBuilder actual = new StringBuilder();
        char comilla = 0; boolean bloque = false;
        for (String linea : texto.split("\\R",-1)) {
            String limpia = linea.trim();
            if (comilla == 0 && !bloque && limpia.toUpperCase(java.util.Locale.ROOT).startsWith("DELIMITER ")) {
                if (!actual.toString().isBlank()) throw new IllegalArgumentException("DELIMITER dentro de una sentencia incompleta.");
                delimitador = limpia.substring(10).trim();
                if (delimitador.isEmpty()) throw new IllegalArgumentException("Delimitador SQL vacío.");
                continue;
            }
            for (int i=0;i<linea.length();i++) {
                char c = linea.charAt(i);
                char siguiente = i+1 < linea.length() ? linea.charAt(i+1) : '\0';
                if (bloque) { if(c=='*' && siguiente=='/') {bloque=false;i++;actual.append(' ');} continue; }
                if (comilla != 0) {
                    actual.append(c);
                    if (c=='\\' && siguiente!='\0') actual.append(linea.charAt(++i));
                    else if(c==comilla) {
                        if(siguiente==comilla) actual.append(linea.charAt(++i)); else comilla=0;
                    }
                    continue;
                }
                if (c=='-' && siguiente=='-' && (i+2==linea.length() || Character.isWhitespace(linea.charAt(i+2)))) break;
                if (c=='#') break;
                if (c=='/' && siguiente=='*') { bloque=true;i++;continue; }
                if(c=='\'' || c=='"' || c=='`') {comilla=c;actual.append(c);continue;}
                if(linea.startsWith(delimitador,i)) {
                    if(!actual.toString().isBlank()) sentencias.add(actual.toString().trim());
                    actual.setLength(0); i+=delimitador.length()-1;
                } else actual.append(c);
            }
            actual.append('\n');
        }
        if(comilla!=0 || bloque) throw new IllegalArgumentException("Script SQL incompleto.");
        if(!actual.toString().isBlank()) sentencias.add(actual.toString().trim());
        return sentencias;
    }
}
