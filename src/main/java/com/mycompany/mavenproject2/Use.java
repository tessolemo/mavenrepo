
package com.mycompany.mavenproject2;


import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import java.io.Serializable;
import java.util.List; // Assurez-vous d'avoir cet import si InputParameter/OutputParameter contiennent des List<Item>

@XmlAccessorType(XmlAccessType.FIELD) // Pas @XmlRootElement car c'est une balise imbriquée
public class Use implements Serializable {

    @XmlAttribute(name = "type")
    private String type;

    @XmlAttribute(name = "serviceName")
    private String serviceName;

    @XmlAttribute(name = "order")
    private String order;

    @XmlAttribute(name = "manually")
    private String manually;

    @XmlAttribute(name = "location")
    private String location;

    @XmlElement(name = "inputParameter") // <--- Ce champ doit exister
    private InputParameter inputParameter;

    @XmlElement(name = "outputParameter") // <--- Ce champ doit exister
    private OutputParameter outputParameter;

    // Constructeur par défaut nécessaire pour JAXB
    public Use() {
    }

    // --- Getters et Setters pour les attributs ---
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public String getOrder() {
        return order;
    }

    public void setOrder(String order) {
        this.order = order;
    }

    public String getManually() {
        return manually;
    }

    public void setManually(String manually) {
        this.manually = manually;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    // --- Getters et Setters pour inputParameter et outputParameter ---
    // *** CES MÉTHODES DOIVENT ABSOLUMENT ÊTRE PRÉSENTES ***

    public InputParameter getInputParameter() {
        return inputParameter;
    }

    public void setInputParameter(InputParameter inputParameter) {
        this.inputParameter = inputParameter;
    }

    public OutputParameter getOutputParameter() { // <-- C'est la méthode manquante !
        return outputParameter;
    }

    public void setOutputParameter(OutputParameter outputParameter) {
        this.outputParameter = outputParameter;
    }
    // *****************************************************************
}