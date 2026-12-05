package br.org.edu.ifrn.LojaUsuario.mensageria;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class EnviarLog {

    private static final String QUEUE_NAME = "fila_logs";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    public static void enviar(String quemFez, String cargo, String acao, String afetado, String resultado) {
        try {
            ConnectionFactory factory = new ConnectionFactory();
            factory.setHost("163.176.90.156");
            factory.setPort(5672);
            factory.setUsername("guest");
            factory.setPassword("guest");
            factory.setConnectionTimeout(2000);

            Map<String, Object> payload = new HashMap<>();
            payload.put("quemFez", quemFez);
            payload.put("cargo", cargo);
            payload.put("acao", acao);
            payload.put("afetado", afetado);
            payload.put("resultado", resultado);
            payload.put("dataHora", LocalDateTime.now().toString());

            try (Connection connection = factory.newConnection(); Channel channel = connection.createChannel()) {
                channel.queueDeclare(QUEUE_NAME, true, false, false, null);
                String json = objectMapper.writeValueAsString(payload);
                channel.basicPublish("", QUEUE_NAME, null, json.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            System.out.println("Aviso RabbitMQ (log não enviado): " + e.getMessage());
        }
    }
}