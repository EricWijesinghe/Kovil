package com.kovil.ai.api;

/** Vector math shared by callers that rank with embeddings. */
public final class Vectors {

  private Vectors() {}

  /** Cosine similarity in [-1,1]; 0 when either vector has zero norm or lengths differ. */
  public static double cosine(float[] a, float[] b) {
    if (a.length != b.length) {
      return 0.0;
    }
    double dot = 0.0;
    double na = 0.0;
    double nb = 0.0;
    for (int i = 0; i < a.length; i++) {
      dot += (double) a[i] * b[i];
      na += (double) a[i] * a[i];
      nb += (double) b[i] * b[i];
    }
    if (na == 0.0 || nb == 0.0) {
      return 0.0;
    }
    return dot / (Math.sqrt(na) * Math.sqrt(nb));
  }
}
