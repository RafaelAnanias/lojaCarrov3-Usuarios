package br.org.edu.ifrn.LojaUsuario.controllers;

import br.org.edu.ifrn.LojaUsuario.exception.UsuarioException;
import br.org.edu.ifrn.LojaUsuario.model.Cargo;
import br.org.edu.ifrn.LojaUsuario.model.Usuario;
import br.org.edu.ifrn.LojaUsuario.repository.UsuarioRepository;
import br.org.edu.ifrn.LojaUsuario.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthController controller;

    @Test
    void deveRegistrarClienteComSucesso() {
        Usuario dados = new Usuario();
        dados.setNome("  Rafael  ");
        dados.setEmail("  Rafael@Email.com  ");
        dados.setSenha("123456");

        when(usuarioRepository.existsByEmail("  Rafael@Email.com  ")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("senhaCriptografada");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<Usuario> resposta = controller.registrarCliente(dados);

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        Usuario salvo = resposta.getBody();
        assertNotNull(salvo);
        assertEquals("Rafael", salvo.getNome());
        assertEquals("rafael@email.com", salvo.getEmail());
        assertEquals("senhaCriptografada", salvo.getSenha());
        assertEquals(Cargo.CLIENTE, salvo.getCargo());
    }

    @Test
    void naoDeveRegistrarComDadosObrigatoriosInvalidosOuEmailDuplicado() {
        // Nome vazio
        Usuario semNome = new Usuario();
        semNome.setNome("");
        semNome.setEmail("teste@email.com");
        semNome.setSenha("123456");
        assertThrows(UsuarioException.class, () -> controller.registrarCliente(semNome));

        // Senha curta (< 6 caracteres)
        Usuario senhaCurta = new Usuario();
        senhaCurta.setNome("Rafael");
        senhaCurta.setEmail("teste@email.com");
        senhaCurta.setSenha("123");
        assertThrows(UsuarioException.class, () -> controller.registrarCliente(senhaCurta));

        // E-mail já cadastrado
        Usuario duplicado = new Usuario();
        duplicado.setNome("Rafael");
        duplicado.setEmail("existe@email.com");
        duplicado.setSenha("123456");
        when(usuarioRepository.existsByEmail("existe@email.com")).thenReturn(true);

        assertThrows(UsuarioException.class, () -> controller.registrarCliente(duplicado));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deveAutenticarUsuarioComSucesso() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Admin");
        usuario.setEmail("admin@lojacarro.com");
        usuario.setSenha("hashSenha");
        usuario.setCargo(Cargo.ADMIN);

        when(usuarioRepository.findByEmail("admin@lojacarro.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("admin123", "hashSenha")).thenReturn(true);
        when(jwtService.gerarToken(usuario)).thenReturn("token-jwt-valido");

        ResponseEntity<?> resposta = controller.login(Map.of(
                "email", "admin@lojacarro.com",
                "senha", "admin123"
        ));

        assertEquals(HttpStatus.OK, resposta.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) resposta.getBody();
        assertNotNull(body);
        assertEquals("token-jwt-valido", body.get("token"));
        assertEquals("ADMIN", body.get("cargo"));
    }

    @Test
    void naoDeveAutenticarComSenhaIncorretaOuEmailInexistente() {
        Usuario usuario = new Usuario();
        usuario.setEmail("cliente@email.com");
        usuario.setSenha("hashCorreto");

        when(usuarioRepository.findByEmail("cliente@email.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senhaErrada", "hashCorreto")).thenReturn(false);

        assertThrows(UsuarioException.class, () -> controller.login(Map.of(
                "email", "cliente@email.com",
                "senha", "senhaErrada"
        )));

        when(usuarioRepository.findByEmail("naoexiste@email.com")).thenReturn(Optional.empty());
        assertThrows(UsuarioException.class, () -> controller.login(Map.of(
                "email", "naoexiste@email.com",
                "senha", "123456"
        )));
    }
}