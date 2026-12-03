package queueflow.model;

/**
 * Resumen de un servicio leído de la vista vw_EstadisticasServicio.
 * Los promedios están en segundos y son null cuando todavía no hay datos suficientes.
 */
public record EstadisticaServicio(int idServicio, String servicio, boolean activo,
                                  int enEspera, int enAtencion, int finalizados, int cancelados, int total,
                                  Double promEsperaPendientesSeg, Double promEsperaAtendidosSeg,
                                  Double promEsperaCanceladosSeg, Double promAtencionSeg) { }
