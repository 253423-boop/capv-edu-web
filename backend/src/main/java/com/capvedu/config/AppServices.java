package com.capvedu.config;

import com.capvedu.repository.AcademicRepository;
import com.capvedu.repository.AvailabilityRepository;
import com.capvedu.repository.GradeRepository;
import com.capvedu.repository.HealthRepository;
import com.capvedu.repository.InMemoryAvailabilityRepository;
import com.capvedu.repository.InMemoryGradeRepository;
import com.capvedu.repository.InMemoryReportRepository;
import com.capvedu.repository.InMemoryReservationRepository;
import com.capvedu.repository.InMemorySecurityRepository;
import com.capvedu.repository.InMemoryAcademicRepository;
import com.capvedu.repository.InMemoryPackageRepository;
import com.capvedu.repository.InMemoryReceiptRepository;
import com.capvedu.repository.InMemoryTeacherRepository;
import com.capvedu.repository.InMemoryTransferDataRepository;
import com.capvedu.repository.JdbcAcademicRepository;
import com.capvedu.repository.JdbcAvailabilityRepository;
import com.capvedu.repository.JdbcGradeRepository;
import com.capvedu.repository.JdbcPackageRepository;
import com.capvedu.repository.JdbcPasswordResetTokenRepository;
import com.capvedu.repository.JdbcReceiptRepository;
import com.capvedu.repository.JdbcRefreshTokenRepository;
import com.capvedu.repository.JdbcHealthRepository;
import com.capvedu.repository.JdbcReportRepository;
import com.capvedu.repository.JdbcReservationRepository;
import com.capvedu.repository.JdbcTeacherRepository;
import com.capvedu.repository.JdbcTransferDataRepository;
import com.capvedu.repository.JdbcUserRepository;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.PasswordResetTokenRepository;
import com.capvedu.repository.ReceiptRepository;
import com.capvedu.repository.RefreshTokenRepository;
import com.capvedu.repository.ReportRepository;
import com.capvedu.repository.ReservationRepository;
import com.capvedu.repository.TeacherRepository;
import com.capvedu.repository.TransferDataRepository;
import com.capvedu.repository.UserRepository;
import com.capvedu.security.JwtService;
import com.capvedu.security.PasswordService;
import com.capvedu.service.AuthService;
import com.capvedu.service.AcademicService;
import com.capvedu.service.AvailabilityService;
import com.capvedu.service.GradeService;
import com.capvedu.service.HealthService;
import com.capvedu.service.PackageService;
import com.capvedu.service.ReceiptService;
import com.capvedu.service.ReportService;
import com.capvedu.service.ReservationService;
import com.capvedu.service.StudentDashboardService;
import com.capvedu.service.StudentHistoryService;
import com.capvedu.service.StudentService;
import com.capvedu.service.TeacherDashboardService;
import com.capvedu.service.TeacherService;
import com.capvedu.service.TransferDataService;
import com.capvedu.service.UserStatusService;
import com.capvedu.storage.FileStorage;
import com.capvedu.storage.LocalFileStorage;
import com.capvedu.storage.S3FileStorage;
import com.zaxxer.hikari.HikariDataSource;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public final class AppServices implements AutoCloseable {
    private final HikariDataSource dataSource;
    private final S3Client s3Client;
    private final HealthService healthService;
    private final AuthService authService;
    private final AcademicService academicService;
    private final StudentService studentService;
    private final TeacherService teacherService;
    private final UserStatusService userStatusService;
    private final PackageService packageService;
    private final TransferDataService transferDataService;
    private final ReceiptService receiptService;
    private final AvailabilityService availabilityService;
    private final ReservationService reservationService;
    private final GradeService gradeService;
    private final ReportService reportService;
    private final StudentDashboardService studentDashboardService;
    private final StudentHistoryService studentHistoryService;
    private final TeacherDashboardService teacherDashboardService;
    private final JwtService jwtService;

    private AppServices(
            HikariDataSource dataSource,
            S3Client s3Client,
            HealthService healthService,
            AuthService authService,
            AcademicService academicService,
            StudentService studentService,
            TeacherService teacherService,
            UserStatusService userStatusService,
            PackageService packageService,
            TransferDataService transferDataService,
            ReceiptService receiptService,
            AvailabilityService availabilityService,
            ReservationService reservationService,
            GradeService gradeService,
            ReportService reportService,
            StudentDashboardService studentDashboardService,
            StudentHistoryService studentHistoryService,
            TeacherDashboardService teacherDashboardService,
            JwtService jwtService
    ) {
        this.dataSource = dataSource;
        this.s3Client = s3Client;
        this.healthService = healthService;
        this.authService = authService;
        this.academicService = academicService;
        this.studentService = studentService;
        this.teacherService = teacherService;
        this.userStatusService = userStatusService;
        this.packageService = packageService;
        this.transferDataService = transferDataService;
        this.receiptService = receiptService;
        this.availabilityService = availabilityService;
        this.reservationService = reservationService;
        this.gradeService = gradeService;
        this.reportService = reportService;
        this.studentDashboardService = studentDashboardService;
        this.studentHistoryService = studentHistoryService;
        this.teacherDashboardService = teacherDashboardService;
        this.jwtService = jwtService;
    }

    public static AppServices create(AppConfig config) {
        HikariDataSource dataSource = null;
        if (!config.dbPassword().isBlank()) {
            dataSource = DatabaseConfig.createDataSource(config);
        }

        HealthRepository healthRepository = new JdbcHealthRepository(dataSource);
        HealthService healthService = new HealthService(healthRepository);
        PasswordService passwordService = new PasswordService(config.bcryptCost());
        JwtService jwtService = new JwtService(
                config.jwtSecret(),
                config.jwtIssuer(),
                config.accessTokenDuration(),
                config.refreshTokenDuration()
        );
        UserRepository userRepository;
        RefreshTokenRepository refreshTokenRepository;
        PasswordResetTokenRepository passwordResetTokenRepository;
        AcademicRepository academicRepository;
        if (dataSource == null) {
            InMemorySecurityRepository memory = new InMemorySecurityRepository(passwordService, config.demoAuthEnabled());
            userRepository = memory;
            refreshTokenRepository = memory;
            passwordResetTokenRepository = memory;
            academicRepository = new InMemoryAcademicRepository(config.demoAuthEnabled());
        } else {
            userRepository = new JdbcUserRepository(dataSource);
            refreshTokenRepository = new JdbcRefreshTokenRepository(dataSource);
            passwordResetTokenRepository = new JdbcPasswordResetTokenRepository(dataSource);
            academicRepository = new JdbcAcademicRepository(dataSource);
        }
        AuthService authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordResetTokenRepository,
                passwordService,
                jwtService,
                config.refreshTokenDuration()
        );
        AcademicService academicService = new AcademicService(academicRepository);
        TeacherRepository teacherRepository;
        if (dataSource == null) {
            teacherRepository = new InMemoryTeacherRepository(userRepository, academicRepository);
        } else {
            teacherRepository = new JdbcTeacherRepository(dataSource);
        }
        TeacherService teacherService = new TeacherService(userRepository, teacherRepository, passwordService);
        UserStatusService userStatusService = new UserStatusService(userRepository);

        PackageRepository packageRepository;
        TransferDataRepository transferDataRepository;
        ReceiptRepository receiptRepository;
        if (dataSource == null) {
            packageRepository = new InMemoryPackageRepository(config.demoAuthEnabled());
            transferDataRepository = new InMemoryTransferDataRepository(config.demoAuthEnabled());
            receiptRepository = new InMemoryReceiptRepository();
        } else {
            packageRepository = new JdbcPackageRepository(dataSource);
            transferDataRepository = new JdbcTransferDataRepository(dataSource);
            receiptRepository = new JdbcReceiptRepository(dataSource);
        }
        StudentService studentService = new StudentService(userRepository, packageRepository);
        S3Client s3Client = buildS3Client(config);
        FileStorage fileStorage = buildFileStorage(config, s3Client);
        PackageService packageService = new PackageService(packageRepository, receiptRepository);
        TransferDataService transferDataService = new TransferDataService(transferDataRepository);
        ReceiptService receiptService = new ReceiptService(receiptRepository, packageRepository, fileStorage, config.maxReceiptBytes());

        AvailabilityRepository availabilityRepository;
        ReservationRepository reservationRepository;
        if (dataSource == null) {
            availabilityRepository = new InMemoryAvailabilityRepository(teacherRepository, userRepository);
            reservationRepository = new InMemoryReservationRepository(availabilityRepository, userRepository, packageRepository);
        } else {
            availabilityRepository = new JdbcAvailabilityRepository(dataSource, userRepository);
            reservationRepository = new JdbcReservationRepository(dataSource, availabilityRepository, userRepository);
        }
        AvailabilityService availabilityService = new AvailabilityService(availabilityRepository, reservationRepository);
        GradeRepository gradeRepository;
        ReportRepository reportRepository;
        if (dataSource == null) {
            gradeRepository = new InMemoryGradeRepository(reservationRepository, userRepository);
            reportRepository = new InMemoryReportRepository();
        } else {
            gradeRepository = new JdbcGradeRepository(dataSource, userRepository);
            reportRepository = new JdbcReportRepository(dataSource);
        }
        ReservationService reservationService = new ReservationService(
                reservationRepository, availabilityRepository, packageRepository, gradeRepository);
        GradeService gradeService = new GradeService(gradeRepository, reservationRepository);
        ReportService reportService = new ReportService(reportRepository);

        StudentDashboardService studentDashboardService = new StudentDashboardService(
                packageRepository, reservationRepository, gradeRepository);
        StudentHistoryService studentHistoryService = new StudentHistoryService(
                reservationRepository, gradeRepository);
        TeacherDashboardService teacherDashboardService = new TeacherDashboardService(
                availabilityRepository, reservationRepository, gradeRepository);

        return new AppServices(
                dataSource, s3Client, healthService, authService, academicService,
                studentService, teacherService, userStatusService,
                packageService, transferDataService, receiptService,
                availabilityService, reservationService,
                gradeService, reportService, studentDashboardService,
                studentHistoryService, teacherDashboardService, jwtService
        );
    }

    public HealthService healthService() {
        return healthService;
    }

    public AuthService authService() {
        return authService;
    }

    public AcademicService academicService() {
        return academicService;
    }

    public StudentService studentService() {
        return studentService;
    }

    public TeacherService teacherService() {
        return teacherService;
    }

    public UserStatusService userStatusService() {
        return userStatusService;
    }

    public PackageService packageService() {
        return packageService;
    }

    public TransferDataService transferDataService() {
        return transferDataService;
    }

    public ReceiptService receiptService() {
        return receiptService;
    }

    public AvailabilityService availabilityService() {
        return availabilityService;
    }

    public ReservationService reservationService() {
        return reservationService;
    }

    public GradeService gradeService() {
        return gradeService;
    }

    public ReportService reportService() {
        return reportService;
    }

    public StudentDashboardService studentDashboardService() {
        return studentDashboardService;
    }

    public StudentHistoryService studentHistoryService() {
        return studentHistoryService;
    }

    public TeacherDashboardService teacherDashboardService() {
        return teacherDashboardService;
    }

    public JwtService jwtService() {
        return jwtService;
    }

    @Override
    public void close() {
        if (dataSource != null) {
            dataSource.close();
        }
        if (s3Client != null) {
            s3Client.close();
        }
    }

    private static S3Client buildS3Client(AppConfig config) {
        if (!"s3".equals(config.fileStorage())) {
            return null;
        }
        return S3Client.builder()
                .region(Region.of(config.awsRegion()))
                .build();
    }

    private static FileStorage buildFileStorage(AppConfig config, S3Client s3Client) {
        if ("s3".equals(config.fileStorage())) {
            return new S3FileStorage(s3Client, config.s3Bucket(), config.s3Prefix());
        }
        return new LocalFileStorage(config.uploadDirectory());
    }
}
