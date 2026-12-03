package jogo;

import util.Mat4;

/**
 * Uma coisa do cenário: árvore, arbusto, pedra ou moeda.
 * Só guarda DADOS (onde está, tamanho, se bloqueia). Quem desenha é o render/.
 */
public class Objeto {

	public enum Tipo { PINHEIRO, ARVORE, ARBUSTO, PEDRA_GRANDE, PEDRA_SOLTA, MOEDA }

	public Tipo tipo;
	public float x, y, z;
	public float escala = 1;
	public float rotY = 0;          // giro em volta do eixo Y (variedade visual)
	public float raio;              // raio do "cilindro" de colisão (no chão)
	public boolean coletada = false;            // moedas
	public Mat4 rolamento = new Mat4();         // pedra solta: quanto já rolou

	public Objeto(Tipo tipo, float x, float z, float escala, float rotY) {
		this.tipo = tipo;
		this.x = x;
		this.z = z;
		this.escala = escala;
		this.rotY = rotY;
		switch (tipo) {
		case PINHEIRO:     raio = 0.45f * escala; break;   // só o tronco bloqueia
		case ARVORE:       raio = 0.50f * escala; break;
		case PEDRA_GRANDE: raio = 1.00f * escala; break;
		case PEDRA_SOLTA:  raio = 0.50f * escala; break;
		case ARBUSTO:      raio = 0.90f * escala; break;
		default:           raio = 0;
		}
		assentaNoChao();
	}

	/** Não dá para atravessar: árvores e pedras. (arbusto e moeda: passa por dentro) */
	public boolean bloqueia() {
		return tipo == Tipo.PINHEIRO || tipo == Tipo.ARVORE || tipo == Tipo.ARBUSTO
			|| tipo == Tipo.PEDRA_GRANDE || tipo == Tipo.PEDRA_SOLTA;
	}

	public boolean empurravel() {
		return tipo == Tipo.PEDRA_SOLTA;
	}

	/** Coloca o objeto em cima do morro (y = altura do terreno). */
	public void assentaNoChao() {
		float h = Terreno.altura(x, z);
		if (tipo == Tipo.PEDRA_SOLTA)       y = h + 0.40f * escala;   // centro da pedra acima do chão
		else if (tipo == Tipo.MOEDA)        y = h + 1.0f;             // flutuando
		else                                y = h - 0.15f;            // um pouco enterrado (morro inclinado)
	}
}
