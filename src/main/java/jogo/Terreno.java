package jogo;

/**
 * Os MORROS do mundo novo.
 *
 * A altura do chão em cada ponto (x, z) é uma soma de senos e cossenos com
 * frequências diferentes (ondas grandes + ondas menores = morros "naturais").
 *
 * ATENÇÃO: a MESMA fórmula está no cenaVertex.txt (função altura). O shader
 * usa para levantar os vértices do chão; o Java usa para colocar o ogro, as
 * árvores, as pedras e as moedas em cima do morro. Se mudar uma, mude a outra.
 *
 * Em volta do triângulo (onde o ogro chega) o chão é plano: uma "clareira".
 */
public class Terreno {

	public static final float CLAREIRA_X = 0;
	public static final float CLAREIRA_Z = Jogo.PORTAL_Z;
	public static final float CLAREIRA_RAIO = 12;     // totalmente plano até aqui
	public static final float CLAREIRA_SUAVE = 35;    // daqui para fora, morros inteiros

	public static float altura(float x, float z) {
		double h = 3.0 * Math.sin(x * 0.031) * Math.cos(z * 0.027)          // morros grandes
				 + 1.6 * Math.sin(x * 0.067 + z * 0.051 + 1.3)               // médios
				 + 0.8 * Math.sin(x * 0.13 - z * 0.11 + 2.1) * Math.cos(z * 0.09); // pequenos

		// clareira: multiplica por 0 perto do triângulo e vai até 1 longe dele
		double dx = x - CLAREIRA_X, dz = z - CLAREIRA_Z;
		double d = Math.sqrt(dx * dx + dz * dz);
		return (float) (h * suave(CLAREIRA_RAIO, CLAREIRA_SUAVE, d));
	}

	/** smoothstep do GLSL: 0 antes de a, 1 depois de b, curva suave no meio */
	static double suave(double a, double b, double x) {
		double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}
}
