package com.mycompany.mavenproject2;


// Nouveaux imports Jakarta XML Binding (JAXB)
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
public class Contexte implements Serializable {

    private static final long serialVersionUID = 1L;

    @XmlElement(name = "item")
    private List<Item> items;

    // Constructeur par défaut
    public Contexte() {
        this.items = new ArrayList<>();
    }

    // Getters et Setters
    public List<Item> getItems() {
        if (items == null) {
            items = new ArrayList<>();
        }
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }
}