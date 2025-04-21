package com.abm.pubserver.constants;

public final class Constants {

    public static final String BID = "bid";
    public static final String UID = "uid";
    public static final String TIMESTAMP = "ts";
    public static final String ORDER_ID = "oid";
    public static final String CREATIVE_ID = "cid";
    public static final String LINE_ITEM_ID = "lid";
    public static final String API_KEY = "apiKey";
    public static final String IDFA = "idfa";
    public static final String PLACEMENT = "placement";
    public static final String EVENT = "event";
    public static final String SURVEY = "survey";
    public static final String QUESTION = "q";
    public static final String RESPONSE = "resp";

    public static final String COMMA = ",";

    public static final String GCS_BEACON_PATH_PREFIX = "ads-beacon-server/data/";
    public static final String CURRENT_BEACON_CONFIG_DIR = "current/";

    public static final String GCS_MEDIATION_PATH_PREFIX = "ads-mediation-svc/data/";
    public static final String CURRENT_APP_SETUP_VIEW_DIR = "shared/app_setup/current/";

    public static final String CURRENT_NETWORK_DIR = "mediation/network/current/";
    public static final String PREV_NETWORK_DIR = "mediation/network/prev/";

    // vast related
    public static final String TAG_ABM_REGION = "abmregion";
    public static final String TAG_ABM_DEMAND = "abmd";
    public static final String TAG_ABM_SLOT = "abms";
    public static final String TAG_ADM_HAS_VAST = "adm_has_vast";
    public static final String ABM_PRICE = "abmp";
    public static final String ABM_USER_ID = "abm_user_id";
    public static final String PUBLISHER_APP_ID = "publisher_app_id";
    public static final String VAST_API_METER_NAME = "vast_api";
    public static final String ADM_API_METER_NAME = "adm_api";
    public static final String ABM_ADM_API = "abm_adm";
    public static final String VAST_TAG_URI = "vast_tag_uri";
    public static final String EMPTY_QUERY_PARAMS = "empty_query_params";
    public static final String MOCK_VAST_TAG_URI = "mock_vast_tag_uri";
    public static final String AD_TAG_URI_ID = "adtagurid";
    public static final String MINIMUM_PRICE = "mp";
    public static final String NO_BID_FOUND = "N_B_F";
    public static final String NO_ADM_FOUND = "N_A_F";
    public static final String NETWORK_VAST_NOT_APPLICABLE = "N_V_N_A";
    public static final String INTERNAL_RUNTIME_ERROR = "I_R_E";
    public static final String INTERNAL_RUNTIME_ERROR_OTHER = "I_R_E_O";
    public static final String INTERNAL_MARSHALLING_ERROR = "I_M_E";
    public static final String INTERNAL_TIMEOUT_ERROR = "I_T_E";

    public static final String ADM = "adm";

    public static final String PANGLE = "Pangle";
    public static final String MICROSOFT = "Microsoft";
    public static final String SMARTCLIP = "Smartclip";
    public static final int AMAZON_NETWORK_ID = 4;
    public static final int PANGLE_NETWORK_ID = 6;
    public static final int MICROSOFT_NETWORK_ID = 9;
    public static final int THETRADEDESK_NETWORK_ID = 11;
    public static final int MAGNITE_NETWORK_ID = 12;
    public static final int SMARTCLIP_NETWORK_ID = 14;

    public static final String IAB_EMPTY_VAST_RESPONSE = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
            "<VAST version=\"4.2\" xsi:schemaLocation=\"vast.xsd\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">\n" +
            "     <Error></Error>\n" +
            "</VAST>";

    public static final String AUCTION_PRICE_MACRO = "${AUCTION_PRICE}";

    public static final String AD_UNIT_ID = "auid";

    public static final String CONTEXT_PUBSERVER = "PUBSERVER";
}
