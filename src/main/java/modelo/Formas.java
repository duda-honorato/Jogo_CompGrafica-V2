package modelo;

import java.util.ArrayList;
import java.util.Random;

/**
 * Cria as malhas do cenário DIRETO NO CÓDIGO (sem arquivo .obj):
 * árvores, arbustos, pedras e moeda, no estilo "low poly".
 *
 * Cada triângulo recebe a normal da própria face (normal "chapada"), por isso
 * aparecem as facetas. A cor vai no atributo "cor" de cada vértice.
 */
public class Formas {

	// ---------------- cores (paleta GÓTICA: roxo escuro, verde escuro e preto) ----------------
	static final float[] TRONCO       = { 0.07f, 0.05f, 0.06f };   // quase preto
	static final float[] ROXO_ESCURO  = { 0.22f, 0.07f, 0.28f };
	static final float[] ROXO         = { 0.34f, 0.12f, 0.40f };
	static final float[] VERDE_ESCURO = { 0.07f, 0.19f, 0.10f };
	static final float[] VERDE        = { 0.12f, 0.26f, 0.13f };
	static final float[] PRETO        = { 0.035f, 0.03f, 0.045f };
	static final float[][] FOLHAGEM   = { ROXO_ESCURO, ROXO, VERDE_ESCURO, VERDE, PRETO };
	static final float[] PEDRA       = { 0.46f, 0.46f, 0.44f };
	static final float[] PEDRA_SOLTA = { 0.55f, 0.50f, 0.42f };
	static final float[] OURO        = { 1.00f, 0.78f, 0.20f };

	// ---------------- formas prontas ----------------

	/** Pinheiro gótico: tronco preto + 4 cones escuros alternando roxo, verde e preto. */
	public static Malha pinheiro() {
		Construtor c = new Construtor();
		c.cilindro(0, 0, 0, 0.25f, 0.15f, 2.0f, 7, TRONCO);
		// cada cone vai de uma cor (embaixo) para outra (na ponta): degradê
		c.cilindro(0, 1.0f, 0, 1.7f, 0, 2.3f, 9, PRETO, VERDE_ESCURO);
		c.cilindro(0, 2.1f, 0, 1.4f, 0, 2.0f, 9, VERDE_ESCURO, ROXO_ESCURO);
		c.cilindro(0, 3.1f, 0, 1.05f, 0, 1.8f, 9, PRETO, ROXO_ESCURO);
		c.cilindro(0, 4.0f, 0, 0.7f, 0, 1.7f, 9, ROXO_ESCURO, ROXO);
		return c.cria();
	}

	/**
	 * Árvore GÓTICA (≈ 7 m): tronco torto em 4 pedaços, galhos finos saindo em
	 * volta (com a ponta caída) e copa VOLUMOSA feita de várias "bolas"
	 * irregulares, cada uma misturando duas cores da paleta (roxo, verde, preto).
	 * 'semente' muda o formato: semente 1, 2 e 3 dão 3 árvores diferentes.
	 */
	public static Malha arvoreGotica(int semente) {
		Construtor c = new Construtor();
		Random r = new Random(semente * 7919L);

		// ---- tronco torto: 4 segmentos que "desviam" um pouco para os lados ----
		float[][] p = new float[5][];
		p[0] = new float[] { 0, 0, 0 };
		float[] raios = { 0.42f, 0.32f, 0.24f, 0.16f, 0.08f };
		for (int k = 1; k < 5; k++) {
			p[k] = new float[] { p[k - 1][0] + (r.nextFloat() - 0.5f) * 0.8f,
								 p[k - 1][1] + 1.35f,
								 p[k - 1][2] + (r.nextFloat() - 0.5f) * 0.8f };
			c.tubo(p[k - 1], p[k], raios[k - 1], raios[k], 6, TRONCO);
		}

		// ---- galhos: saem do meio para cima do tronco, abertos em volta ----
		int galhos = 6;
		for (int g = 0; g < galhos; g++) {
			int seg = 1 + r.nextInt(3);                               // de qual pedaço do tronco sai
			float t = r.nextFloat();
			float[] base = mistura(p[seg], p[seg + 1], t);
			double ang = 2 * Math.PI * g / galhos + r.nextFloat() * 0.6;
			float comp = 1.6f + r.nextFloat() * 1.2f;
			float[] fim = { base[0] + (float) Math.cos(ang) * comp,
							base[1] + 0.7f + r.nextFloat() * 0.8f,
							base[2] + (float) Math.sin(ang) * comp };
			c.tubo(base, fim, 0.12f, 0.05f, 5, TRONCO);

			// pontinha caída (dá o ar "gótico", de galho seco)
			float[] ponta = { fim[0] + (float) Math.cos(ang) * 0.6f, fim[1] - 0.45f, fim[2] + (float) Math.sin(ang) * 0.6f };
			c.tubo(fim, ponta, 0.05f, 0.015f, 4, TRONCO);

			// tufo de folhas no fim do galho
			float raio = 0.9f + r.nextFloat() * 0.6f;
			c.esfera(fim[0], fim[1] + 0.2f, fim[2], raio, raio * 0.8f, 0.4f, 6, 9,
					 semente * 100 + g, cor(r), cor(r));
		}

		// ---- copa central grande no topo + 3 bolas em volta (volume) ----
		float[] topo = p[4];
		c.esfera(topo[0], topo[1], topo[2], 1.9f, 1.5f, 0.4f, 7, 11, semente * 100 + 50, cor(r), cor(r));
		for (int k = 0; k < 3; k++) {
			double a = 2 * Math.PI * k / 3 + r.nextFloat();
			float rr = 1.2f + r.nextFloat() * 0.4f;
			c.esfera(topo[0] + (float) Math.cos(a) * 1.4f, topo[1] - 0.6f + r.nextFloat() * 0.5f,
					 topo[2] + (float) Math.sin(a) * 1.4f, rr, rr * 0.85f, 0.4f, 6, 9,
					 semente * 100 + 60 + k, cor(r), cor(r));
		}
		return c.cria();
	}

	/** Arbusto: 3 bolinhas baixas e escuras (dá para passar por dentro). */
	public static Malha arbusto() {
		Construtor c = new Construtor();
		c.esfera(0, 0.35f, 0, 0.8f, 0.6f, 0.3f, 6, 8, 21, VERDE_ESCURO, ROXO_ESCURO);
		c.esfera(0.6f, 0.3f, 0.2f, 0.55f, 0.45f, 0.3f, 5, 7, 22, ROXO_ESCURO, PRETO);
		c.esfera(-0.5f, 0.25f, -0.3f, 0.5f, 0.4f, 0.3f, 5, 7, 23, VERDE, VERDE_ESCURO);
		return c.cria();
	}

	static float[] cor(Random r) {
		return FOLHAGEM[r.nextInt(FOLHAGEM.length)];
	}

	static float[] mistura(float[] a, float[] b, float t) {
		return new float[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
	}

	/** Pedra grande (não dá para atravessar nem empurrar). Raio ≈ 1. */
	public static Malha pedraGrande() {
		Construtor c = new Construtor();
		c.esfera(0, 0.35f, 0, 1.0f, 0.75f, 0.35f, 6, 9, 31, PEDRA);
		return c.cria();
	}

	/** Pedra solta (empurrável). Raio ≈ 0.5, centrada (rola em volta do centro). */
	public static Malha pedraSolta() {
		Construtor c = new Construtor();
		c.esfera(0, 0, 0, 0.5f, 0.45f, 0.3f, 6, 8, 41, PEDRA_SOLTA);
		return c.cria();
	}

	/** Moeda: cilindro achatado deitado no eixo Y (o model a coloca em pé). */
	public static Malha moeda() {
		Construtor c = new Construtor();
		c.cilindro(0, -0.04f, 0, 0.35f, 0.35f, 0.08f, 16, OURO);
		return c.cria();
	}

	// =====================================================================
	// Construtor: junta triângulos (11 floats por vértice, igual à Malha)
	// =====================================================================
	static class Construtor {
		ArrayList<Float> d = new ArrayList<>();

		/** triângulo anti-horário com normal da face, uma cor só */
		void tri(float[] a, float[] b, float[] c, float[] cor) {
			tri(a, b, c, cor, cor, cor);
		}

		/** triângulo anti-horário com normal da face e uma cor por vértice */
		void tri(float[] a, float[] b, float[] c, float[] ca, float[] cb, float[] cc) {
			float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
			float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
			float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
			float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (l < 1e-8f) return;
			nx /= l; ny /= l; nz /= l;
			float[][] pontos = { a, b, c }, cores = { ca, cb, cc };
			for (int v = 0; v < 3; v++) {
				float[] p = pontos[v], cor = cores[v];
				d.add(p[0]); d.add(p[1]); d.add(p[2]);
				d.add(cor[0]); d.add(cor[1]); d.add(cor[2]);
				d.add(nx); d.add(ny); d.add(nz);
				d.add(0f); d.add(0f);
			}
		}

		/**
		 * Cilindro (ou cone, se raioTopo = 0) em pé, base em (x, y, z).
		 */
		void cilindro(float x, float y, float z, float raioBase, float raioTopo, float altura, int lados, float[] cor) {
			cilindro(x, y, z, raioBase, raioTopo, altura, lados, cor, cor);
		}

		/** Cilindro/cone com degradê: corBase embaixo, corTopo em cima. */
		void cilindro(float x, float y, float z, float raioBase, float raioTopo, float altura, int lados,
					  float[] cor, float[] corTopo) {
			for (int i = 0; i < lados; i++) {
				double a0 = 2 * Math.PI * i / lados, a1 = 2 * Math.PI * (i + 1) / lados;
				float[] b0 = { x + raioBase * (float) Math.cos(a0), y, z + raioBase * (float) Math.sin(a0) };
				float[] b1 = { x + raioBase * (float) Math.cos(a1), y, z + raioBase * (float) Math.sin(a1) };
				float[] t0 = { x + raioTopo * (float) Math.cos(a0), y + altura, z + raioTopo * (float) Math.sin(a0) };
				float[] t1 = { x + raioTopo * (float) Math.cos(a1), y + altura, z + raioTopo * (float) Math.sin(a1) };
				float[] centroBase = { x, y, z }, centroTopo = { x, y + altura, z };
				// lateral (2 triângulos; se for cone, o segundo vira um ponto e é ignorado)
				tri(b0, t1, b1, cor, corTopo, cor);
				tri(b0, t0, t1, cor, corTopo, corTopo);
				// tampas
				tri(centroBase, b0, b1, cor);
				if (raioTopo > 0) tri(centroTopo, t1, t0, corTopo);
			}
		}

		/**
		 * Tubo (cilindro "deitado" em qualquer direção) de p0 até p1.
		 * Monta uma base (u, w) perpendicular ao eixo e faz o círculo nela.
		 */
		void tubo(float[] p0, float[] p1, float r0, float r1, int lados, float[] cor) {
			float ex = p1[0] - p0[0], ey = p1[1] - p0[1], ez = p1[2] - p0[2];
			float l = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
			ex /= l; ey /= l; ez /= l;
			// u = eixo x (qualquer vetor não paralelo ao eixo)
			float ax = Math.abs(ey) < 0.9f ? 0 : 1, ay = Math.abs(ey) < 0.9f ? 1 : 0;
			float ux = ay * ez, uy = -ax * ez, uz = ax * ey - ay * ex;
			float lu = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
			ux /= lu; uy /= lu; uz /= lu;
			// w = eixo x u
			float wx = ey * uz - ez * uy, wy = ez * ux - ex * uz, wz = ex * uy - ey * ux;
			for (int i = 0; i < lados; i++) {
				double a0 = 2 * Math.PI * i / lados, a1 = 2 * Math.PI * (i + 1) / lados;
				float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
				float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
				float[] b0 = { p0[0] + (ux * c0 + wx * s0) * r0, p0[1] + (uy * c0 + wy * s0) * r0, p0[2] + (uz * c0 + wz * s0) * r0 };
				float[] b1 = { p0[0] + (ux * c1 + wx * s1) * r0, p0[1] + (uy * c1 + wy * s1) * r0, p0[2] + (uz * c1 + wz * s1) * r0 };
				float[] t0 = { p1[0] + (ux * c0 + wx * s0) * r1, p1[1] + (uy * c0 + wy * s0) * r1, p1[2] + (uz * c0 + wz * s0) * r1 };
				float[] t1 = { p1[0] + (ux * c1 + wx * s1) * r1, p1[1] + (uy * c1 + wy * s1) * r1, p1[2] + (uz * c1 + wz * s1) * r1 };
				tri(b0, b1, t1, cor);
				tri(b0, t1, t0, cor);
			}
		}

		/** Esfera de uma cor só. */
		void esfera(float cx, float cy, float cz, float raio, float raioVertical, float irregular,
					int faixas, int setores, int semente, float[] cor) {
			esfera(cx, cy, cz, raio, raioVertical, irregular, faixas, setores, semente, cor, cor);
		}

		/**
		 * Esfera irregular (latitude x longitude) com o raio "sacudido" em cada
		 * vértice — vira pedra ou copa de árvore. 'achata' = raio vertical.
		 */
		void esfera(float cx, float cy, float cz, float raio, float raioVertical, float irregular,
					int faixas, int setores, int semente, float[] corA, float[] corB) {
			float[][][] p = new float[faixas + 1][setores + 1][];
			float[][][] cores = new float[faixas + 1][setores + 1][];   // cor de cada vértice
			for (int i = 0; i <= faixas; i++) {
				double lat = Math.PI * i / faixas;               // 0 = topo, PI = base
				for (int j = 0; j <= setores; j++) {
					double lon = 2 * Math.PI * j / setores;
					// mesmo "sacudido" para o vértice repetido da emenda e dos polos
					float k = 1 + irregular * (ruido(semente, i, (i == 0 || i == faixas) ? 0 : j % setores) - 0.5f);
					float sx = (float) (Math.sin(lat) * Math.cos(lon));
					float sy = (float) Math.cos(lat);
					float sz = (float) (Math.sin(lat) * Math.sin(lon));
					p[i][j] = new float[] { cx + sx * raio * k, cy + sy * raioVertical * k, cz + sz * raio * k };
					// mistura as duas cores com outro "ruído": manchas de corA e corB
					float t = ruido(semente + 977, i, (i == 0 || i == faixas) ? 0 : j % setores);
					cores[i][j] = Formas.mistura(corA, corB, t);
				}
			}
			for (int i = 0; i < faixas; i++) {
				for (int j = 0; j < setores; j++) {
					float[] a = p[i][j], b = p[i][j + 1], c = p[i + 1][j], e = p[i + 1][j + 1];
					float[] ca = cores[i][j], cb = cores[i][j + 1], cc = cores[i + 1][j], ce = cores[i + 1][j + 1];
					tri(a, b, c, ca, cb, cc);    // anti-horário visto de fora
					tri(b, e, c, cb, ce, cc);
				}
			}
		}

		static float ruido(int semente, int i, int j) {
			long h = semente * 374761393L + i * 668265263L + j * 2147483647L;
			h = (h ^ (h >>> 13)) * 1274126177L;
			return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
		}

		Malha cria() {
			float[] a = new float[d.size()];
			for (int i = 0; i < a.length; i++) a[i] = d.get(i);
			return new Malha(a);
		}
	}
}
