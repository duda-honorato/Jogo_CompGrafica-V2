package render;

import jogo.Jogo;
import jogo.Mundo;
import jogo.Objeto;
import modelo.Formas;
import modelo.Malha;
import shaders.Shader;
import util.Mat4;

/**
 * Desenha as árvores, arbustos, pedras e moedas do Mundo.
 * Cada TIPO tem uma malha só (criada uma vez); cada objeto só muda a matriz model
 * (posição, giro e tamanho). Ou seja: a mesma malha de pinheiro é desenhada
 * várias vezes, em lugares diferentes.
 */
public class Cenario {
	Malha pinheiro, arbusto, pedraGrande, pedraSolta, moeda;
	Malha[] arvores;                          // 3 árvores góticas diferentes
	static final float DISTANCIA_MAX = 125f;   // mais longe que isso a névoa já escondeu

	public Cenario() {
		pinheiro    = Formas.pinheiro();
		arvores     = new Malha[] { Formas.arvoreGotica(1), Formas.arvoreGotica(2), Formas.arvoreGotica(3) };
		arbusto     = Formas.arbusto();
		pedraGrande = Formas.pedraGrande();
		pedraSolta  = Formas.pedraSolta();
		moeda       = Formas.moeda();
	}

	/** O shader "cena" já está ativo (start) com view/projection/luzes. */
	public void desenha(Shader s, Jogo jogo) {
		float px = jogo.personagem.x, pz = jogo.personagem.z;

		s.setInt("ehChao", 0);
		s.setInt("terreno", 0);
		s.setFloat("interp", 0);
		s.setInt("temTextura", 0);
		s.setInt("usaCorVertice", 1);    // cor vem de cada vértice
		s.setVec3("corBase", 1, 1, 1);
		s.setFloat("revelacao", 1);      // cenário sempre "completo"
		s.setFloat("forcaEspecular", 0.15f); // Phong: folhas e pedras com pouco brilho
		s.setFloat("expoente", 12);

		for (Objeto o : jogo.mundo.proximos(px, pz, Mundo.RAIO_CHUNKS)) {
			float dx = o.x - px, dz = o.z - pz;
			if (dx * dx + dz * dz > DISTANCIA_MAX * DISTANCIA_MAX) continue;
			if (o.tipo == Objeto.Tipo.MOEDA && o.coletada) continue;

			// model = Translação * (rotação) * Escala
			Mat4 model = Mat4.translacao(o.x, o.y, o.z);
			Malha malha;
			switch (o.tipo) {
			case PINHEIRO:     malha = pinheiro;    model.mul(Mat4.rotacaoY(o.rotY)); break;
			case ARVORE:       // escolhe 1 das 3 árvores pelo giro sorteado (sempre a mesma para cada árvore)
				malha = arvores[(int) (o.rotY * 1000) % 3]; model.mul(Mat4.rotacaoY(o.rotY)); break;
			case ARBUSTO:      malha = arbusto;     model.mul(Mat4.rotacaoY(o.rotY)); break;
			case PEDRA_GRANDE: malha = pedraGrande; model.mul(Mat4.rotacaoY(o.rotY)); break;
			case PEDRA_SOLTA:  malha = pedraSolta;  model.mul(o.rolamento);           break; // rola
			default: // MOEDA: flutua, sobe e desce e gira em volta de Y
				malha = moeda;
				float t = jogo.mundo.tempo;
				model = Mat4.translacao(o.x, o.y + 0.15f * (float) Math.sin(t * 2 + o.x), o.z);
				model.mul(Mat4.rotacaoY(t * 2.5f + o.rotY));
				model.mul(Mat4.rotacaoX((float) Math.PI / 2));   // deixa a moeda "em pé"
				s.setVec3("emissivo", 0.35f, 0.25f, 0.02f);     // brilho dourado
				s.setFloat("forcaEspecular", 1.2f);             // metal: reflexo forte e pequeno
				s.setFloat("expoente", 40);
				break;
			}
			model.mul(Mat4.escala(o.escala, o.escala, o.escala));

			s.setMat4("model", model);
			malha.desenha();
			if (o.tipo == Objeto.Tipo.MOEDA) {
				s.setVec3("emissivo", 0, 0, 0);
				s.setFloat("forcaEspecular", 0.15f);
				s.setFloat("expoente", 12);
			}
		}

		s.setInt("usaCorVertice", 0);
	}
}
