import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
// javac Servidor.java Cliente.java

public class Cliente {
    private static final String HOST = "localhost";
    private static final int PORTA = 5000;

    public static void main(String[] args) {
        try (
            Socket socket = new Socket(HOST, PORTA);
            PrintWriter saida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
            BufferedReader entrada = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
            )
        ) {
            saida.println("Solicitando processamento do arquivo A.txt");

            String resposta = entrada.readLine();
            System.out.println(resposta);
        } catch (IOException e) {
            System.err.println("Nao foi possivel conectar ao servidor: " + e.getMessage());
        }
    }
}
