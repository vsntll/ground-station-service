package dev.groundstation.decode;

import dev.groundstation.domain.RawFrame;
import dev.groundstation.domain.Telemetry;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class DecoderRegistry {

    private final Map<Integer, FrameDecoder> byType;

    public DecoderRegistry(List<FrameDecoder> decoders) {
        // toMap throws on a duplicate type, so two decoders can't silently claim one type
        this.byType = decoders.stream().collect(Collectors.toMap(FrameDecoder::type, Function.identity()));
    }

    /** Empty for types with no decoder (e.g. COMMAND, or custom send_frame types). */
    public Optional<Telemetry> decode(RawFrame f) {
        return Optional.ofNullable(byType.get(f.type())).map(d -> d.decode(f));
    }
}
