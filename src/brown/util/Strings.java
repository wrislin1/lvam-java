package brown.util;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;

public class Strings {
    public static final String LANE_CONFIGURATIONS = "Lane Configurations";

	public static final String VOLUME = "Traffic Volume (veh/h)";
	public static final String VOLUME_TWSC = "Traffic Vol, veh/h";
	public static final String LANE_GRP_LOS = "LnGrp LOS";
	public static final String LANE_GRP_LOS_TWSC = "HCM Lane LOS";
	
	public static final String TWSC_START_LANE_DETAILS = "Minor Lane/Major Mvmt";
	public static final String INTERSECTION_SUMMARY = "Intersection Summary";
	
	public static final String CONTROL_DELAY = "Ctrl Delay";
	public static final String LOS = "LOS";
	public static final String LEVEL_OF_SERVICE = "Level of Service";

	public static final String LANE_GRP_VCRATIO = "V/C Ratio(X)";
	public static final String LANE_GRP_DELAY = "LnGrp Delay(d),s/veh";
	public static final String LANE_GRP_95PQ = "%ile BackOfQ(95%),veh/ln";

	public static final String LANE_GRP_VCRATIO_TWSC = "HCM Lane V/C Ratio";
	public static final String LANE_GRP_DELAY_TWSC = "HCM Control Delay (s)";
	public static final String LANE_GRP_95PQ_TWSC = "HCM 95th %tile Q(veh)";

	// Row label for the start of the AWSC lane details. Note that the extra
	// white space is intentional
	public static final String AWSC_START_LANE_DETAILS = "Lane        ";

	public static String getWorkingPath() {
		String path = Strings.class.getProtectionDomain().getCodeSource().getLocation().getPath();
		String decodedPath;
		try {
			decodedPath = URLDecoder.decode(path, "UTF-8");
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
			decodedPath = ".";
		}
		return decodedPath;
	}
}
