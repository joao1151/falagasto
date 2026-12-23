package br.com.falagasto.draft;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/drafts")
class DraftController {

    record TextRequest(
            @NotBlank(message = "Escreva o que você gastou.")
            @Size(max = 500, message = "Escreva em até 500 caracteres.")
            String text) {}

    record Capabilities(boolean audio) {}

    private final DraftService drafts;

    DraftController(DraftService drafts) {
        this.drafts = drafts;
    }

    @GetMapping("/capabilities")
    Capabilities capabilities() {
        return new Capabilities(drafts.understandsAudio());
    }

    @PostMapping("/text")
    DraftResponse fromText(@Valid @RequestBody TextRequest request) {
        return drafts.fromText(request.text());
    }

    @PostMapping(path = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    DraftResponse fromAudio(@RequestPart("audio") MultipartFile audio) throws IOException {
        return drafts.fromAudio(AudioClip.of(audio.getBytes(), audio.getContentType()));
    }
}
