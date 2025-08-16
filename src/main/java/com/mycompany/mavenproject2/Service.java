package com.mycompany.mavenproject2;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@XmlRootElement(name = "service")
@XmlAccessorType(XmlAccessType.FIELD)
public class Service implements Serializable {

    @XmlAttribute(name = "type")
    private String type;

    @XmlAttribute(name = "name")
    private String name;

    @XmlElement(name = "contexte")
    private Contexte contexte;

    @XmlElement(name = "use")
    private List<Use> uses;

    @XmlElement(name = "provide")
    private Provide provide;
    
    @XmlAttribute(name = "color")
    private String color; 

    
    // AJOUTÉ: Pour gérer les services imbriqués dans Artefact.xml
    // Cette annotation est CRUCIALE pour que JAXB mappe les balises <service> imbriquées
    @XmlElement(name = "service")
    private List<Service> services; // Liste pour les sous-services (enfants)
    
    // AJOUTÉ: Champ pour les messages d'erreur (non persistant en XML)
    private transient String errorMessage;

    // --- CONSTRUCTEUR(S) ---
    public Service() {
        this.uses = new ArrayList<>();
        this.services = new ArrayList<>(); // IMPORTANT: Initialiser aussi cette liste
    }


    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Contexte getContexte() {
        return contexte;
    }

    public void setContexte(Contexte contexte) {
        this.contexte = contexte;
    }

    public List<Use> getUses() {
        return uses;
    }

    public void setUses(List<Use> uses) {
        this.uses = uses;
    }

    public void addUse(Use use) {
        if (this.uses == null) {
            this.uses = new ArrayList<>();
        }
        this.uses.add(use);
    }

    public Provide getProvide() {
        return provide;
    }

    public void setProvide(Provide provide) {
        this.provide = provide;
    }

    // AJOUTÉ: GETTER & SETTER pour les services imbriqués (pour Artefact.xml)
    public List<Service> getServices() {
        return services;
    }

    public void setServices(List<Service> services) {
        this.services = services;
    }
    
     public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    // AJOUTÉ: GETTER & SETTER pour errorMessage
    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}