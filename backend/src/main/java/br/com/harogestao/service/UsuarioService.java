package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.usuario.AlterarSenhaRequest;
import br.com.harogestao.dto.usuario.AtualizarUsuarioRequest;
import br.com.harogestao.dto.usuario.CriarUsuarioRequest;
import br.com.harogestao.dto.usuario.UsuarioResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Usuários da empresa. O dono cadastra gestores e motoboys; o gestor cadastra motoboys.
 */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final Map<Papel, Set<Papel>> PODE_GERENCIAR = Map.of(
            Papel.DONO, Set.of(Papel.GESTOR, Papel.MOTOBOY),
            Papel.GESTOR, Set.of(Papel.MOTOBOY));

    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional(readOnly = true)
    public UsuarioResponse eu() {
        Long id = autenticado.atual().id();
        return usuarioRepository.findById(id)
                .map(UsuarioResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", id));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return usuarioRepository.findByEmpresaIdOrderByNomeAsc(empresaId).stream()
                .map(UsuarioResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarMotoboysAtivos() {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return usuarioRepository.findByEmpresaIdAndPapelAndAtivoTrueOrderByNomeAsc(empresaId, Papel.MOTOBOY).stream()
                .map(UsuarioResponse::from).toList();
    }

    @Transactional
    public UsuarioResponse criar(CriarUsuarioRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        exigirPermissaoSobre(atual, request.papel());
        String email = request.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Já existe um usuário com o e-mail " + email);
        }
        Usuario usuario = new Usuario();
        usuario.setEmpresa(empresaRepository.getReferenceById(atual.empresaIdObrigatoria()));
        usuario.setNome(request.nome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setPapel(request.papel());
        usuario.setCriadoEm(LocalDateTime.now(clock));
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, AtualizarUsuarioRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Usuario usuario = buscarGerenciavel(atual, id);
        usuario.setNome(request.nome().trim());
        usuario.setAtivo(request.ativo());
        return UsuarioResponse.from(usuario);
    }

    @Transactional
    public void alterarSenha(Long id, AlterarSenhaRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Usuario usuario = id.equals(atual.id())
                ? usuarioRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário", id))
                : buscarGerenciavel(atual, id);
        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
    }

    /** Busca um motoboy ativo da empresa do usuário logado. */
    @Transactional(readOnly = true)
    public Usuario buscarMotoboy(Long empresaId, Long motoboyId) {
        Usuario motoboy = usuarioRepository.findByIdAndEmpresaId(motoboyId, empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Motoboy", motoboyId));
        if (motoboy.getPapel() != Papel.MOTOBOY) {
            throw new BusinessRuleException("O usuário informado não é motoboy");
        }
        if (!motoboy.isAtivo()) {
            throw new BusinessRuleException("O motoboy está inativo");
        }
        return motoboy;
    }

    private Usuario buscarGerenciavel(UsuarioAutenticado atual, Long id) {
        Usuario usuario = usuarioRepository.findByIdAndEmpresaId(id, atual.empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", id));
        exigirPermissaoSobre(atual, usuario.getPapel());
        return usuario;
    }

    private void exigirPermissaoSobre(UsuarioAutenticado atual, Papel alvo) {
        if (!PODE_GERENCIAR.getOrDefault(atual.papel(), Set.of()).contains(alvo)) {
            throw new AccessDeniedException("Sem permissão para gerenciar usuários com papel " + alvo);
        }
    }
}
