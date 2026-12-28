package com.origincrow.qrservice.service.scan;

import com.origincrow.qrservice.entity.QrScanLog;
import com.origincrow.qrservice.entity.QrToken;
import com.origincrow.qrservice.repository.QrScanLogRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QrScanRecorderTest {

    private final QrScanLogRepository repository = mock(QrScanLogRepository.class);
    private final QrScanRecorder recorder = new QrScanRecorder(repository);

    @Test
    @DisplayName("Guarda el QR, la prenda, el resultado y recorta códigos muy largos")
    void savesScan() {
        QrToken qrToken = new QrToken(3L, 8L, "OC-2026-0008-CCCC", "url", "ACTIVO", LocalDateTime.now(), null, 0);

        recorder.record("OC-2026-0008-CCCC", qrToken, QrScanRecorder.AUTENTICA);
        recorder.record("X".repeat(500), null, QrScanRecorder.NO_ENCONTRADO);

        ArgumentCaptor<QrScanLog> captor = ArgumentCaptor.forClass(QrScanLog.class);
        verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());

        QrScanLog authentic = captor.getAllValues().get(0);
        assertThat(authentic.getQrTokenId()).isEqualTo(3L);
        assertThat(authentic.getGarmentUnitId()).isEqualTo(8L);
        assertThat(authentic.getResultado()).isEqualTo("AUTENTICA");
        assertThat(authentic.getFecha()).isNotNull();

        QrScanLog fake = captor.getAllValues().get(1);
        assertThat(fake.getQrTokenId()).isNull();
        assertThat(fake.getTokenConsultado()).hasSize(100);
    }

    @Test
    @DisplayName("Si la base de datos falla, el escaneo público no se interrumpe")
    void neverThrows() {
        when(repository.save(any(QrScanLog.class))).thenThrow(new IllegalStateException("BD caída"));

        assertThatCode(() -> recorder.record("OC-1", null, QrScanRecorder.NO_ENCONTRADO)).doesNotThrowAnyException();
    }
}
