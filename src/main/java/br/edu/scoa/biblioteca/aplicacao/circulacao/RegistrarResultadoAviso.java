package br.edu.scoa.biblioteca.aplicacao.circulacao;
import br.edu.scoa.biblioteca.dominio.circulacao.Aviso;
public final class RegistrarResultadoAviso {
    private final RepositorioAvisos avisos;
    public RegistrarResultadoAviso(RepositorioAvisos avisos) {
        this.avisos = avisos;
    }
    public Aviso executar(long avisoId, String resultado) {
        if (avisoId <= 0 || resultado == null || resultado.isBlank()) throw new AvisoException(ErroAviso.ENTRADA_INVALIDA);
        Aviso aviso = avisos.consultar(avisoId).orElseThrow(
                () -> new AvisoException(ErroAviso.AVISO_NAO_ENCONTRADO));
        return avisos.atualizar(new Aviso(aviso.id(), aviso.emprestimoId(), aviso.pessoaId(), aviso.dataVencimento(), aviso.dataAviso(), resultado.trim()));
    }
}