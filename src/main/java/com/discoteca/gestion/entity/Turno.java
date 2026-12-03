package com.discoteca.gestion.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Turno de trabajo. Solo puede existir un turno abierto a la vez: la columna
 * {@code abierto} vale TRUE mientras esta activo y NULL cuando se cierra, y
 * tiene un indice unico que lo garantiza en la base de datos.
 */
@Entity
@Table(name = "turno")
public class Turno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fecha_apertura", nullable = false)
    private LocalDateTime fechaApertura = LocalDateTime.now();

    @Column(name = "fecha_cierre")
    private LocalDateTime fechaCierre;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoTurno estado = EstadoTurno.ABIERTO;

    /** Bandera tecnica para el indice unico del turno abierto. */
    @Column(name = "abierto", unique = true)
    private Boolean abierto = Boolean.TRUE;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "responsable_id", nullable = false, foreignKey = @ForeignKey(name = "fk_turno_responsable"))
    private Usuario responsable;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cerrado_por", foreignKey = @ForeignKey(name = "fk_turno_cierre"))
    private Usuario cerradoPor;

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "total_productos", precision = 12, scale = 2)
    private BigDecimal totalProductos;

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "total_entradas", precision = 12, scale = 2)
    private BigDecimal totalEntradas;

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    @Column(name = "total_recaudado", precision = 12, scale = 2)
    private BigDecimal totalRecaudado;

    @Column(name = "total_ingresos")
    private Integer totalIngresos;

    @Column(name = "total_incidencias")
    private Integer totalIncidencias;

    @Size(max = 300, message = "Las observaciones admiten maximo 300 caracteres")
    @Column(name = "observaciones", length = 300)
    private String observaciones;

    public Turno() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getFechaApertura() {
        return fechaApertura;
    }

    public void setFechaApertura(LocalDateTime fechaApertura) {
        this.fechaApertura = fechaApertura;
    }

    public LocalDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(LocalDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public EstadoTurno getEstado() {
        return estado;
    }

    public void setEstado(EstadoTurno estado) {
        this.estado = estado;
    }

    public Boolean getAbierto() {
        return abierto;
    }

    public void setAbierto(Boolean abierto) {
        this.abierto = abierto;
    }

    public Usuario getResponsable() {
        return responsable;
    }

    public void setResponsable(Usuario responsable) {
        this.responsable = responsable;
    }

    public Usuario getCerradoPor() {
        return cerradoPor;
    }

    public void setCerradoPor(Usuario cerradoPor) {
        this.cerradoPor = cerradoPor;
    }

    public BigDecimal getTotalProductos() {
        return totalProductos;
    }

    public void setTotalProductos(BigDecimal totalProductos) {
        this.totalProductos = totalProductos;
    }

    public BigDecimal getTotalEntradas() {
        return totalEntradas;
    }

    public void setTotalEntradas(BigDecimal totalEntradas) {
        this.totalEntradas = totalEntradas;
    }

    public BigDecimal getTotalRecaudado() {
        return totalRecaudado;
    }

    public void setTotalRecaudado(BigDecimal totalRecaudado) {
        this.totalRecaudado = totalRecaudado;
    }

    public Integer getTotalIngresos() {
        return totalIngresos;
    }

    public void setTotalIngresos(Integer totalIngresos) {
        this.totalIngresos = totalIngresos;
    }

    public Integer getTotalIncidencias() {
        return totalIncidencias;
    }

    public void setTotalIncidencias(Integer totalIncidencias) {
        this.totalIncidencias = totalIncidencias;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public boolean estaAbierto() {
        return estado == EstadoTurno.ABIERTO;
    }
}
