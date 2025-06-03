package vn.f19.contrast.constant;

import java.time.format.DateTimeFormatter;

public class Constant {

    public static class PAGE {
        public static final int DEFAULT_PAGE_NUMBER = 0;
        public static final int DEFAULT_SIZE = 10;
        public static final int DEFAULT_EXPORT_SIZE = 999999;
    }

    public static class ROLE {
        public static final String ADMIN = "ADMIN";
        public static final String USER = "USER";
    }

    public static class DATE_TIME {
        public static final DateTimeFormatter simpleDate = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    }

    public static class EXCEL_CONFIG {
        public static final String COMMON_DATA = "Common";
        public static final String TABLE_DATA = "Data";
    }

    public static class MINIO_PATH_CONFIG {
        public static final String AVATAR_USER = "users/";
        public static final String AVATAR_DEFAULT_PATH = "users/default-avatar";

        public static final String DEFAULT_MALE_AVATAR = AVATAR_DEFAULT_PATH + "/" + DEFAULT_AVATAR.NAM + ".png";
        public static final String DEFAULT_FEMALE_AVATAR = AVATAR_DEFAULT_PATH + "/" + DEFAULT_AVATAR.NU + ".png";
        public static final String DEFAULT_OTHER_AVATAR = AVATAR_DEFAULT_PATH + "/" + DEFAULT_AVATAR.KHAC + ".png";
    }

    public static class DEFAULT_AVATAR {
        public static final String NAM = "avatar-nam";
        public static final String NU = "avatar-nu";
        public static final String KHAC = "avatar-khac";
    }
}
