package com.educaflow.tramites.marco.prueba;

import com.axelor.auth.db.User;
import com.axelor.db.ValueEnum;
import com.axelor.db.annotations.Widget;
import com.axelor.meta.db.MetaFile;
import com.educaflow.subsystem.expedientes.db.ExpedienteResoluble;
import jakarta.persistence.Column;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.Length;

/** El expediente del trámite de prueba, como lo generaría su domains.xml. No está en la base de datos ni en la aplicación. */
public class Ayuda extends ExpedienteResoluble {

    public enum Decision implements ValueEnum<String> {
        CONCEDER, DENEGAR, DEVOLVER;

        @Override
        public String getValue() {
            return name();
        }
    }

    public enum Forma implements ValueEnum<String> {
        TRANSFERENCIA, EFECTIVO;

        @Override
        public String getValue() {
            return name();
        }
    }

    @Widget(title = "Es urgente")
    private Boolean urgente;

    @Widget(title = "Motivo de la urgencia")
    @Column(length = Length.LONG32)
    private String motivoUrgencia;

    @Widget(title = "Fecha de la compra")
    private LocalDate fechaCompra;

    @Widget(title = "Presupuesto")
    @ManyToOne
    private MetaFile presupuesto;

    @Widget(title = "Tutor")
    @ManyToOne
    private User tutor;

    @Widget(title = "Instructor")
    @ManyToOne
    private User instructor;

    @Widget(title = "Opinión del tutor")
    @Column(length = Length.LONG32)
    private String opinion;

    @Widget(title = "Decisión")
    private Decision decision;

    @Widget(title = "Forma de pago")
    private Forma forma;

    @Widget(title = "Importe")
    private BigDecimal importe;

    @Widget(title = "Fecha de la concesión")
    private LocalDate fechaConcesion;

    @Widget(title = "Cuenta")
    private String cuenta;

    @Widget(title = "Motivo de la denegación")
    @Column(length = Length.LONG32)
    private String motivoDenegacion;

    @Widget(title = "Motivo de la devolución")
    @Column(length = Length.LONG32)
    private String motivoDevolucion;

    @Widget(title = "Factura")
    @ManyToOne
    private MetaFile factura;

    @Widget(title = "Respuesta del organismo")
    @ManyToOne
    private MetaFile respuesta;

    @Widget(title = "Informe sin firmar")
    @ManyToOne
    private MetaFile pdfInforme;

    @Widget(title = "Informe")
    @ManyToOne
    private MetaFile pdfInformeFirmado;

    @Widget(title = "Factura presentada")
    @ManyToOne
    private MetaFile pdfFactura;

    @Widget(title = "Resguardo de la factura")
    @ManyToOne
    private MetaFile pdfFacturaRegistrado;

    @Widget(title = "Certificado sin firmar")
    @ManyToOne
    private MetaFile pdfCertificado;

    @Widget(title = "Certificado firmado")
    @ManyToOne
    private MetaFile pdfCertificadoFirmado;

    @Widget(title = "Certificado")
    @ManyToOne
    private MetaFile pdfCertificadoRegistrado;

    public Boolean getUrgente() {
        return Boolean.TRUE.equals(urgente);
    }

    public void setUrgente(Boolean urgente) {
        this.urgente = urgente;
    }

    public String getMotivoUrgencia() {
        return motivoUrgencia;
    }

    public void setMotivoUrgencia(String motivoUrgencia) {
        this.motivoUrgencia = motivoUrgencia;
    }

    public LocalDate getFechaCompra() {
        return fechaCompra;
    }

    public void setFechaCompra(LocalDate fechaCompra) {
        this.fechaCompra = fechaCompra;
    }

    public MetaFile getPresupuesto() {
        return presupuesto;
    }

    public void setPresupuesto(MetaFile presupuesto) {
        this.presupuesto = presupuesto;
    }

    public User getTutor() {
        return tutor;
    }

    public void setTutor(User tutor) {
        this.tutor = tutor;
    }

    public User getInstructor() {
        return instructor;
    }

    public void setInstructor(User instructor) {
        this.instructor = instructor;
    }

    public String getOpinion() {
        return opinion;
    }

    public void setOpinion(String opinion) {
        this.opinion = opinion;
    }

    public Decision getDecision() {
        return decision;
    }

    public void setDecision(Decision decision) {
        this.decision = decision;
    }

    public Forma getForma() {
        return forma;
    }

    public void setForma(Forma forma) {
        this.forma = forma;
    }

    public BigDecimal getImporte() {
        return importe == null ? BigDecimal.ZERO : importe;
    }

    public void setImporte(BigDecimal importe) {
        this.importe = importe;
    }

    public LocalDate getFechaConcesion() {
        return fechaConcesion;
    }

    public void setFechaConcesion(LocalDate fechaConcesion) {
        this.fechaConcesion = fechaConcesion;
    }

    public String getCuenta() {
        return cuenta;
    }

    public void setCuenta(String cuenta) {
        this.cuenta = cuenta;
    }

    public String getMotivoDenegacion() {
        return motivoDenegacion;
    }

    public void setMotivoDenegacion(String motivoDenegacion) {
        this.motivoDenegacion = motivoDenegacion;
    }

    public String getMotivoDevolucion() {
        return motivoDevolucion;
    }

    public void setMotivoDevolucion(String motivoDevolucion) {
        this.motivoDevolucion = motivoDevolucion;
    }

    public MetaFile getFactura() {
        return factura;
    }

    public void setFactura(MetaFile factura) {
        this.factura = factura;
    }

    public MetaFile getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(MetaFile respuesta) {
        this.respuesta = respuesta;
    }

    public MetaFile getPdfInforme() {
        return pdfInforme;
    }

    public void setPdfInforme(MetaFile pdfInforme) {
        this.pdfInforme = pdfInforme;
    }

    public MetaFile getPdfInformeFirmado() {
        return pdfInformeFirmado;
    }

    public void setPdfInformeFirmado(MetaFile pdfInformeFirmado) {
        this.pdfInformeFirmado = pdfInformeFirmado;
    }

    public MetaFile getPdfFactura() {
        return pdfFactura;
    }

    public void setPdfFactura(MetaFile pdfFactura) {
        this.pdfFactura = pdfFactura;
    }

    public MetaFile getPdfFacturaRegistrado() {
        return pdfFacturaRegistrado;
    }

    public void setPdfFacturaRegistrado(MetaFile pdfFacturaRegistrado) {
        this.pdfFacturaRegistrado = pdfFacturaRegistrado;
    }

    public MetaFile getPdfCertificado() {
        return pdfCertificado;
    }

    public void setPdfCertificado(MetaFile pdfCertificado) {
        this.pdfCertificado = pdfCertificado;
    }

    public MetaFile getPdfCertificadoFirmado() {
        return pdfCertificadoFirmado;
    }

    public void setPdfCertificadoFirmado(MetaFile pdfCertificadoFirmado) {
        this.pdfCertificadoFirmado = pdfCertificadoFirmado;
    }

    public MetaFile getPdfCertificadoRegistrado() {
        return pdfCertificadoRegistrado;
    }

    public void setPdfCertificadoRegistrado(MetaFile pdfCertificadoRegistrado) {
        this.pdfCertificadoRegistrado = pdfCertificadoRegistrado;
    }
}
