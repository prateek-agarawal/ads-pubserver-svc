package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.CompanionType;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "companion"
})
public class CompanionAds {

    @XmlElement(name = "Companion")
    protected List<CompanionType> companion;
}