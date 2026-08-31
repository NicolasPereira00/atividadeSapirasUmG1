import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicReference;

public class Servidor {
    private static final int PORTA = 5000;
    private static final Path ARQUIVO_A = Paths.get("A.txt");
    private static final Path ARQUIVO_B = Paths.get("B.txt");
    private static final Object LOCK_ESCRITA = new Object();

    public static void main(String[] args) {
        System.out.println("Servidor iniciado na porta " + PORTA + ".");

        try (ServerSocket serverSocket = new ServerSocket(PORTA)) {
            while (true) {
                Socket cliente = serverSocket.accept();
                new Thread(() -> atenderCliente(cliente)).start();
            }
        } catch (IOException e) {
            System.err.println("Erro ao iniciar o servidor: " + e.getMessage());
        }
    }

    private static void atenderCliente(Socket cliente) {
        String enderecoCliente = cliente.getInetAddress().getHostAddress();

        try (
            Socket socket = cliente;
            BufferedReader entrada = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)
            );
            PrintWriter saida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8)
        ) {
            String requisicao = entrada.readLine();
            System.out.println("Requisicao recebida de " + enderecoCliente + ": " + requisicao);

            AtomicReference<Integer> totalCaracteres = new AtomicReference<>(0);
            AtomicReference<Exception> erroLeitura = new AtomicReference<>();
            AtomicReference<Exception> erroEscrita = new AtomicReference<>();

            Thread threadLeitura = new Thread(() -> {
                try {
                    String conteudo = Files.readString(ARQUIVO_A, StandardCharsets.UTF_8);
                    totalCaracteres.set(conteudo.length());
                } catch (Exception e) {
                    erroLeitura.set(e);
                }
            });

            Thread threadEscrita = new Thread(() -> {
                try {
                    registrarRequisicao(enderecoCliente);
                } catch (Exception e) {
                    erroEscrita.set(e);
                }
            });

            threadLeitura.start();
            threadEscrita.start();

            threadLeitura.join();
            threadEscrita.join();

            if (erroLeitura.get() != null || erroEscrita.get() != null) {
                saida.println("Erro ao processar a requisicao no servidor.");
                mostrarErro("leitura", erroLeitura.get());
                mostrarErro("escrita", erroEscrita.get());
                return;
            }

            saida.println("Requisicao processada com sucesso. O arquivo A.txt possui "
                + totalCaracteres.get() + " caracteres.");
        } catch (IOException e) {
            System.err.println("Erro de comunicacao com o cliente: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Atendimento interrompido: " + e.getMessage());
        }
    }

    private static void registrarRequisicao(String enderecoCliente) throws IOException {
        long numeroProcesso = ProcessHandle.current().pid();
        String dataHora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        String linha = "Processo: " + numeroProcesso
            + " | Data/Hora: " + dataHora
            + " | Cliente: " + enderecoCliente;

        synchronized (LOCK_ESCRITA) {
            try (BufferedWriter writer = Files.newBufferedWriter(
                ARQUIVO_B,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
            )) {
                writer.write(linha);
                writer.newLine();
            }
        }
    }

    private static void mostrarErro(String operacao, Exception erro) {
        if (erro != null) {
            System.err.println("Erro na " + operacao + ": " + erro.getMessage());
        }
    }
}
