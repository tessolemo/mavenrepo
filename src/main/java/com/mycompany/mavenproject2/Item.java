
package com.mycompany.mavenproject2;



import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlValue;
import java.io.Serializable;

@XmlAccessorType(XmlAccessType.FIELD)
public class Item implements Serializable {

    private static final long serialVersionUID = 1L;

    @XmlAttribute(name = "refItem")
    private String refItem;

    @XmlAttribute(name = "name")
    private String name;

    @XmlAttribute(name = "id")
    private String id;
    
    @XmlAttribute(name = "type") // Ajout de l'attribut type
    private String type;

    @XmlValue // For the text content of the <item> tag
    private String value;

    // Default constructor
    public Item() {}

    // Getters and Setters
    public String getRefItem() {
        return refItem;
    }

    public void setRefItem(String refItem) {
        this.refItem = refItem;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}

