package com.abm.pubserver.model.vast;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "creative"
})
public class WrapperCreatives {

    @XmlElement(name = "Creative")
    protected List<WrapperCreative> creative;
}