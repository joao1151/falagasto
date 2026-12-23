package br.com.falagasto.draft;

public class UnsupportedAudioException extends RuntimeException {
    public UnsupportedAudioException() {
        super("Não consegui ler esse áudio. Grave de novo ou escreva o gasto.");
    }
}
