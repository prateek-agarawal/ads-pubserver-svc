package com.abm.pubserver.model.vast;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.math.BigInteger;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "linear",
        "companionAds",
        "nonLinearAds"
})
public class WrapperCreative {

    @XmlElement(name = "Linear")
    protected WrapperLinear linear;

    @XmlElement(name = "CompanionAds")
    protected CompanionAds companionAds;

    @XmlElement(name = "NonLinearAds")
    protected NonLinearAds nonLinearAds;

    @XmlAttribute(name = "id")
    protected String id;

    @XmlAttribute(name = "sequence")
    protected BigInteger sequence;

    @XmlAttribute(name = "AdID")
    protected String adID;
}