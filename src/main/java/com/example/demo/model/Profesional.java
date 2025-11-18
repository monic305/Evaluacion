package com.example.demo.model;

import jakarta.persistence.*;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore; // ← Agrega esta importación

@Entity
@Table(name = "profesional")
public class Profesional {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	private String especialidad;
	private String descripcion;
	private Double calificacion;

	@OneToOne
	@JoinColumn(name = "usuario_id")
	private Usuario usuario;

	@JsonIgnore // ← AGREGA ESTA ANOTACIÓN
	@OneToMany(mappedBy = "profesional")
	private List<Cita> citas;

	@JsonIgnore // ← AGREGA ESTA ANOTACIÓN
	@OneToMany(mappedBy = "profesional")
	private List<Servicio> servicios;

	// Getters y Setters
	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getEspecialidad() {
		return especialidad;
	}

	public void setEspecialidad(String especialidad) {
		this.especialidad = especialidad;
	}

	public String getDescripcion() {
		return descripcion;
	}

	public void setDescripcion(String descripcion) {
		this.descripcion = descripcion;
	}

	public Double getCalificacion() {
		return calificacion;
	}

	public void setCalificacion(Double calificacion) {
		this.calificacion = calificacion;
	}

	public Usuario getUsuario() {
		return usuario;
	}

	public void setUsuario(Usuario usuario) {
		this.usuario = usuario;
	}

	public List<Cita> getCitas() {
		return citas;
	}

	public void setCitas(List<Cita> citas) {
		this.citas = citas;
	}

	public List<Servicio> getServicios() {
		return servicios;
	}

	public void setServicios(List<Servicio> servicios) {
		this.servicios = servicios;
	}

	@Override
	public String toString() {
		return "Profesional{" + "id=" + id + ", especialidad='" + especialidad + '\'' + ", descripcion='" + descripcion
				+ '\'' + ", calificacion=" + calificacion + '}';
	}

	public Object getNombre() {
		// TODO Auto-generated method stub
		return null;
	}
}