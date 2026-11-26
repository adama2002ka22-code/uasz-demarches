package sn.uasz.demarches.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Encodeur QR Code autonome (ISO/IEC 18004, mode Byte, correction d'erreur L, versions 1 a 6).
 * Aucune dependance externe requise : produit une matrice boolean[][] scannable par tout smartphone.
 */
@Component
public class QrCodeGenerator {

    // Capacites (octets utiles), nombre d'octets de code et nombre d'octets EC (Version 1..6, niveau L, 1 bloc)
    private static final int[] TOTAL_CODEWORDS = {0, 26, 44, 70, 100, 134, 172};
    private static final int[] EC_CODEWORDS    = {0,  7, 10, 15,  20,  26,  18}; // v6 a 2 blocs de 18 EC
    private static final int[] NUM_BLOCKS      = {0,  1,  1,  1,   1,   1,   2};
    private static final int[][] ALIGN_POS = {
            {}, {}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34}
    };

    public boolean[][] genererMatrice(String texte) {
        byte[] data = texte.getBytes(StandardCharsets.UTF_8);
        int version = choisirVersion(data.length);
        int size = 17 + 4 * version;

        int totalCodewords = TOTAL_CODEWORDS[version];
        int numBlocks = NUM_BLOCKS[version];
        int ecPerBlock = EC_CODEWORDS[version];
        int dataCodewords = totalCodewords - numBlocks * ecPerBlock;

        // 1. Flux de bits : mode Byte (0100) + longueur 8 bits + donnees + terminateur + padding
        int[] bits = new int[dataCodewords * 8];
        int pos = 0;
        pos = appendBits(bits, pos, 0b0100, 4);
        pos = appendBits(bits, pos, data.length, 8);
        for (byte b : data) {
            pos = appendBits(bits, pos, b & 0xFF, 8);
        }
        int terminator = Math.min(4, dataCodewords * 8 - pos);
        pos = appendBits(bits, pos, 0, terminator);
        while (pos % 8 != 0) {
            bits[pos++] = 0;
        }
        byte[] dataBytes = new byte[dataCodewords];
        for (int i = 0; i < pos / 8; i++) {
            int v = 0;
            for (int j = 0; j < 8; j++) v = (v << 1) | bits[i * 8 + j];
            dataBytes[i] = (byte) v;
        }
        int padIdx = 0;
        int[] padBytes = {0xEC, 0x11};
        for (int i = pos / 8; i < dataCodewords; i++) {
            dataBytes[i] = (byte) padBytes[padIdx++ & 1];
        }

        // 2. Correction d'erreur Reed-Solomon et entrelacement
        int blockDataLen = dataCodewords / numBlocks;
        byte[][] blocksData = new byte[numBlocks][blockDataLen];
        byte[][] blocksEc = new byte[numBlocks][ecPerBlock];
        int[] gen = rsGenerator(ecPerBlock);
        for (int b = 0; b < numBlocks; b++) {
            System.arraycopy(dataBytes, b * blockDataLen, blocksData[b], 0, blockDataLen);
            blocksEc[b] = rsRemainder(blocksData[b], gen);
        }

        byte[] full = new byte[totalCodewords];
        int k = 0;
        for (int i = 0; i < blockDataLen; i++) {
            for (int b = 0; b < numBlocks; b++) full[k++] = blocksData[b][i];
        }
        for (int i = 0; i < ecPerBlock; i++) {
            for (int b = 0; b < numBlocks; b++) full[k++] = blocksEc[b][i];
        }

        // 3. Placement des motifs fonctionnels
        boolean[][] modules = new boolean[size][size];
        boolean[][] isFunction = new boolean[size][size];

        drawFinder(modules, isFunction, 0, 0);
        drawFinder(modules, isFunction, size - 7, 0);
        drawFinder(modules, isFunction, 0, size - 7);

        for (int i = 0; i < size; i++) {
            if (!isFunction[6][i]) setFunction(modules, isFunction, 6, i, i % 2 == 0);
            if (!isFunction[i][6]) setFunction(modules, isFunction, i, 6, i % 2 == 0);
        }

        int[] aligns = ALIGN_POS[version];
        for (int ay : aligns) {
            for (int ax : aligns) {
                boolean nearTopLeft = (ax == 6 && ay == 6);
                boolean nearTopRight = (ax == aligns[aligns.length - 1] && ay == 6);
                boolean nearBotLeft = (ax == 6 && ay == aligns[aligns.length - 1]);
                if (!nearTopLeft && !nearTopRight && !nearBotLeft) {
                    drawAlignment(modules, isFunction, ax, ay);
                }
            }
        }

        // Reserver les zones de format (masque 0 applique ensuite)
        reserveFormat(modules, isFunction, size);

        // 4. Placement des bits de donnees en zigzag
        int bitIdx = 0;
        int totalBits = full.length * 8;
        boolean up = true;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) {
                int y = up ? (size - 1 - vert) : vert;
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    if (!isFunction[y][x]) {
                        boolean dark = false;
                        if (bitIdx < totalBits) {
                            dark = ((full[bitIdx >>> 3] >>> (7 - (bitIdx & 7))) & 1) != 0;
                            bitIdx++;
                        }
                        // Masque 0 : (x + y) % 2 == 0
                        if (((x + y) & 1) == 0) dark = !dark;
                        modules[y][x] = dark;
                    }
                }
            }
            up = !up;
        }

        // 5. Ecrire les bits de format (Niveau L = 01, Masque 0 = 000 -> format pre-calcule 0x77C4)
        writeFormatBits(modules, size, 0x77C4);
        return modules;
    }

    public String genererSvg(String texte, int taillePx) {
        boolean[][] m = genererMatrice(texte);
        int n = m.length;
        int quiet = 4;
        int total = n + quiet * 2;
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(taillePx)
          .append("\" height=\"").append(taillePx)
          .append("\" viewBox=\"0 0 ").append(total).append(' ').append(total)
          .append("\" shape-rendering=\"crispEdges\">");
        sb.append("<rect width=\"").append(total).append("\" height=\"").append(total).append("\" fill=\"#ffffff\"/>");
        sb.append("<path fill=\"#0f172a\" d=\"");
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (m[y][x]) {
                    sb.append('M').append(x + quiet).append(' ').append(y + quiet).append("h1v1h-1z");
                }
            }
        }
        sb.append("\"/></svg>");
        return sb.toString();
    }

    private int choisirVersion(int byteLen) {
        for (int v = 1; v <= 6; v++) {
            int dataBytes = TOTAL_CODEWORDS[v] - NUM_BLOCKS[v] * EC_CODEWORDS[v];
            if (byteLen + 2 <= dataBytes) return v;
        }
        throw new IllegalArgumentException("Texte QR trop long (" + byteLen + " octets)");
    }

    private int appendBits(int[] bits, int pos, int val, int len) {
        for (int i = len - 1; i >= 0; i--) {
            bits[pos++] = (val >>> i) & 1;
        }
        return pos;
    }

    private void setFunction(boolean[][] m, boolean[][] f, int y, int x, boolean dark) {
        m[y][x] = dark;
        f[y][x] = true;
    }

    private void drawFinder(boolean[][] m, boolean[][] f, int ox, int oy) {
        int size = m.length;
        for (int dy = -1; dy <= 7; dy++) {
            for (int dx = -1; dx <= 7; dx++) {
                int x = ox + dx, y = oy + dy;
                if (x >= 0 && x < size && y >= 0 && y < size) {
                    boolean dark = dx >= 0 && dx <= 6 && dy >= 0 && dy <= 6
                            && (dx == 0 || dx == 6 || dy == 0 || dy == 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
                    setFunction(m, f, y, x, dark);
                }
            }
        }
    }

    private void drawAlignment(boolean[][] m, boolean[][] f, int cx, int cy) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                setFunction(m, f, cy + dy, cx + dx, dist != 1);
            }
        }
    }

    private void reserveFormat(boolean[][] m, boolean[][] f, int size) {
        for (int i = 0; i <= 8; i++) {
            if (i != 6) {
                f[8][i] = true;
                f[i][8] = true;
            }
        }
        for (int i = size - 8; i < size; i++) {
            f[8][i] = true;
            f[i][8] = true;
        }
        setFunction(m, f, size - 8, 8, true); // Dark module obligatoire
    }

    private void writeFormatBits(boolean[][] m, int size, int formatBits) {
        for (int i = 0; i < 15; i++) {
            boolean bit = ((formatBits >>> (14 - i)) & 1) != 0;
            // Copie 1 (haut-gauche)
            if (i < 6) {
                m[8][i] = bit;
            } else if (i < 8) {
                m[8][i + 1] = bit;
            } else if (i == 8) {
                m[7][8] = bit;
            } else {
                m[14 - i][8] = bit;
            }
            // Copie 2 (bas-gauche et haut-droite)
            if (i < 7) {
                m[size - 1 - i][8] = bit;
            } else {
                m[8][size - 15 + i] = bit;
            }
        }
        m[size - 8][8] = true;
    }

    private int[] rsGenerator(int degree) {
        int[] res = new int[degree];
        res[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                res[j] = gfMul(res[j], root);
                if (j + 1 < degree) res[j] ^= res[j + 1];
            }
            root = gfMul(root, 0x02);
        }
        return res;
    }

    private byte[] rsRemainder(byte[] data, int[] gen) {
        int[] rem = new int[gen.length];
        for (byte b : data) {
            int factor = (b & 0xFF) ^ rem[0];
            System.arraycopy(rem, 1, rem, 0, rem.length - 1);
            rem[rem.length - 1] = 0;
            for (int i = 0; i < gen.length; i++) {
                rem[i] ^= gfMul(gen[i], factor);
            }
        }
        byte[] out = new byte[rem.length];
        for (int i = 0; i < rem.length; i++) out[i] = (byte) rem[i];
        return out;
    }

    private int gfMul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z;
    }
}
