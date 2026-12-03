package jogo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

import util.Mat4;

/**
 * O cenário do mundo novo: árvores, arbustos, pedras e moedas.
 *
 * "Vai carregando o mapa": o mundo é dividido em quadrados de 24 x 24 m
 * (chunks). Quando o ogro chega perto de um chunk que ainda não existe, ele
 * é criado na hora com um sorteio. O sorteio usa uma SEMENTE tirada da
 * posição do chunk, então o mesmo lugar sempre gera as mesmas árvores.
 *
 * Os chunks já criados ficam guardados: moeda pega continua pega e pedra
 * empurrada continua onde você deixou.
 */
public class Mundo {

	public static final float TAM_CHUNK = 24f;
	public static final int RAIO_CHUNKS = 5;            // gera/desenha até 5 chunks de distância (~120 m)
	public static final float RAIO_PERSONAGEM = 0.55f;  // "tamanho" do ogro na colisão
	static final float LIVRE_PERTO_DO_PORTAL = 16f;     // sem obstáculos em volta do triângulo

	HashMap<Long, ArrayList<Objeto>> chunks = new HashMap<>();
	public int moedasPegas = 0;
	public float tempo = 0;                              // para as moedas girarem

	// =================================================================
	// Geração
	// =================================================================

	static long chave(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xffffffffL);
	}

	static int chunkDe(float v) {
		return (int) Math.floor(v / TAM_CHUNK);
	}

	/** Cria os chunks que faltam em volta do ogro. */
	public void carregaEmVolta(float px, float pz) {
		int cx = chunkDe(px), cz = chunkDe(pz);
		for (int i = cx - RAIO_CHUNKS; i <= cx + RAIO_CHUNKS; i++)
			for (int k = cz - RAIO_CHUNKS; k <= cz + RAIO_CHUNKS; k++)
				if (!chunks.containsKey(chave(i, k))) gera(i, k);
	}

	void gera(int cx, int cz) {
		ArrayList<Objeto> lista = new ArrayList<>();
		chunks.put(chave(cx, cz), lista);
		Random r = new Random(cx * 73856093L ^ cz * 19349663L ^ 0x5EEDL);

		sorteia(lista, r, cx, cz, Objeto.Tipo.PINHEIRO,     1 + r.nextInt(3), 0.8f, 1.3f);
		sorteia(lista, r, cx, cz, Objeto.Tipo.ARVORE,       1 + r.nextInt(2), 0.8f, 1.2f);
		sorteia(lista, r, cx, cz, Objeto.Tipo.ARBUSTO,      2 + r.nextInt(3), 0.7f, 1.4f);
		sorteia(lista, r, cx, cz, Objeto.Tipo.PEDRA_GRANDE, r.nextInt(2),     1.0f, 2.0f);
		sorteia(lista, r, cx, cz, Objeto.Tipo.PEDRA_SOLTA,  1 + r.nextInt(2), 0.9f, 1.3f);
		sorteia(lista, r, cx, cz, Objeto.Tipo.MOEDA,        1 + r.nextInt(2), 1.0f, 1.0f);
	}

	void sorteia(ArrayList<Objeto> lista, Random r, int cx, int cz, Objeto.Tipo tipo,
				 int quantos, float escalaMin, float escalaMax) {
		for (int n = 0; n < quantos; n++) {
			for (int tentativa = 0; tentativa < 6; tentativa++) {
				float x = (cx + r.nextFloat()) * TAM_CHUNK;
				float z = (cz + r.nextFloat()) * TAM_CHUNK;
				float escala = escalaMin + r.nextFloat() * (escalaMax - escalaMin);
				float rot = r.nextFloat() * 6.283f;

				// clareira do triângulo: sem obstáculos (moeda pode, mas não colada nele)
				float dx = x - Terreno.CLAREIRA_X, dz = z - Terreno.CLAREIRA_Z;
				float livre = (tipo == Objeto.Tipo.MOEDA) ? 6f : LIVRE_PERTO_DO_PORTAL;
				if (dx * dx + dz * dz < livre * livre) continue;

				Objeto novo = new Objeto(tipo, x, z, escala, rot);
				if (sobrepoe(lista, novo)) continue;   // não nasce uma coisa dentro da outra
				lista.add(novo);
				break;
			}
		}
	}

	boolean sobrepoe(ArrayList<Objeto> lista, Objeto novo) {
		float folga = novo.bloqueia() || novo.tipo == Objeto.Tipo.MOEDA ? 1.5f : 0.3f;
		for (Objeto o : lista) {
			float dx = o.x - novo.x, dz = o.z - novo.z;
			float min = o.raio + novo.raio + folga;
			if (dx * dx + dz * dz < min * min) return true;
		}
		return false;
	}

	// =================================================================
	// Consultas
	// =================================================================

	/** Objetos nos chunks em volta de (x, z), até 'raio' chunks de distância. */
	public ArrayList<Objeto> proximos(float x, float z, int raio) {
		ArrayList<Objeto> res = new ArrayList<>();
		int cx = chunkDe(x), cz = chunkDe(z);
		for (int i = cx - raio; i <= cx + raio; i++)
			for (int k = cz - raio; k <= cz + raio; k++) {
				ArrayList<Objeto> l = chunks.get(chave(i, k));
				if (l != null) res.addAll(l);
			}
		return res;
	}

	// =================================================================
	// Moedas
	// =================================================================

	public void atualiza(float dt, Personagem p) {
		tempo += dt;
		carregaEmVolta(p.x, p.z);

		for (Objeto o : proximos(p.x, p.z, 1)) {
			if (o.tipo != Objeto.Tipo.MOEDA || o.coletada) continue;
			float dx = o.x - p.x, dz = o.z - p.z;
			if (dx * dx + dz * dz < 1.3f * 1.3f) {
				o.coletada = true;
				moedasPegas++;
			}
		}
	}

	// =================================================================
	// Colisão (chamada pelo Personagem depois de andar)
	// =================================================================

	/**
	 * Tira o ogro de dentro de árvores e pedras. Pedra solta: tenta empurrar;
	 * se ela estiver travada (bateu em outra coisa), vira obstáculo.
	 * Tudo em 2D (plano XZ), cada coisa é um círculo.
	 */
	public void resolveColisao(Personagem p) {
		for (Objeto o : proximos(p.x, p.z, 1)) {
			if (!o.bloqueia()) continue;

			float dx = p.x - o.x, dz = p.z - o.z;
			float d = (float) Math.sqrt(dx * dx + dz * dz);
			float min = RAIO_PERSONAGEM + o.raio;
			if (d >= min || d < 1e-5f) continue;       // não está encostando

			float nx = dx / d, nz = dz / d;             // direção: da pedra para o ogro
			float entrou = min - d;                     // quanto o ogro entrou no objeto

			if (o.empurravel() && empurra(o, -nx * entrou, -nz * entrou)) {
				continue;                               // a pedra andou -> caminho livre
			}
			// obstáculo: coloca o ogro de volta na borda (ele "desliza" em volta)
			p.x = o.x + nx * min;
			p.z = o.z + nz * min;
		}
	}

	/** Move a pedra (dx, dz) se não bater em nada. Ela rola enquanto anda. */
	boolean empurra(Objeto pedra, float dx, float dz) {
		float nx = pedra.x + dx, nz = pedra.z + dz;

		for (Objeto o : proximos(nx, nz, 1)) {
			if (o == pedra || !o.bloqueia()) continue;
			float ox = nx - o.x, oz = nz - o.z;
			float min = pedra.raio + o.raio;
			if (ox * ox + oz * oz < min * min) return false;   // travou
		}

		long chaveAntes = chave(chunkDe(pedra.x), chunkDe(pedra.z));
		pedra.x = nx;
		pedra.z = nz;
		pedra.assentaNoChao();

		// rolar: gira em volta do eixo deitado, perpendicular ao movimento
		float dist = (float) Math.sqrt(dx * dx + dz * dz);
		if (dist > 1e-5f) {
			Mat4 giro = Mat4.rotacaoEixo(dz, 0, -dx, dist / (0.45f * pedra.escala));
			pedra.rolamento = Mat4.multiplica(giro, pedra.rolamento);
		}

		// se passou para outro chunk, muda de lista
		long chaveDepois = chave(chunkDe(pedra.x), chunkDe(pedra.z));
		if (chaveDepois != chaveAntes) {
			chunks.get(chaveAntes).remove(pedra);
			if (!chunks.containsKey(chaveDepois)) gera(chunkDe(pedra.x), chunkDe(pedra.z));
			chunks.get(chaveDepois).add(pedra);
		}
		return true;
	}
}
