package lv.ailab.parruna.transcriber;

import lv.semti.morphology.analyzer.Analyzer;
import lv.semti.morphology.analyzer.Wordform;
import lv.semti.morphology.lexicon.Paradigm;
import org.junit.Test;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ApplyParRunaRulesTest {

    public List<Wordform> generateWordforms(String word, int paradigm) throws Exception {
        Analyzer a = new Analyzer();
        return a.generateInflectionsFromParadigm(word, paradigm);
    }


    @Test
    public void csvReadTest() throws IOException {
        ApplyParRunaRules a = new ApplyParRunaRules();
    }


    @Test
    public void rulesApplicationTest() throws IOException {
        ApplyParRunaRules a = new ApplyParRunaRules();
        a.applyRules("slazds");
        a.applyRules("mežs");
        a.applyRules("kooperatīvs");
        a.applyRules("rēgs");
//        assertEquals("slasc", a.applyRules("slazds"));
    }


    @Test
    public void rootPronunciationTest() throws Exception {
        ApplyParRunaRules a = new ApplyParRunaRules();
        String lemma = "slazds";
        String root = "slazd";
        String pronunciation = "slasc";

        assertEquals("slazd", a.generateRootPronunciation(lemma, root, pronunciation));
    }


    @Test
    public void rēgsTest() throws Exception {
        String lemma = "rēgs";
        int lemma_paradigm = 1;
        String pronunciation = "rĒ=ks";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void roksTest() throws Exception {
        String lemma = "roks";
        int lemma_paradigm = 1;
        String pronunciation = "roks";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void grādsTest() throws Exception {
        String lemma = "grāds";
        int lemma_paradigm = 1;
        String pronunciation = "grā=c";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }

    @Test
    public void mežsTest() throws Exception {
        String lemma = "mežs";
        int lemma_paradigm = 1;
        String pronunciation = "meš:";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }

    @Test
    public void vējšTest() throws Exception {
        String lemma = "vējš";
        int lemma_paradigm = 2;
        String pronunciation = "vē=i^š";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void lūznisTest() throws Exception {
        String lemma = "lūznis";
        int lemma_paradigm = 3;
        String pronunciation = "lūqznixs";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void smakaTest() throws Exception {
        String lemma = "smaka";
        int lemma_paradigm = 7;
        String pronunciation = "smak:a";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void daargsTest() throws Exception {
        String lemma = "dārgs";
        int lemma_paradigm = 13;
        String pronunciation = "dārks";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void cerētTest() throws Exception {
        String lemma = "cerēt";
        int lemma_paradigm = 17;
        String pronunciation = "cerē=t";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void celtTest() throws Exception {
        String lemma = "celt";
        int lemma_paradigm = 15;
        String pronunciation = "celqt";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }


    @Test
    public void lemtTest() throws Exception {
        // FIXME: Man ir aizdomas, ka tiks saglabāta intonācija no saknes, pat ja tiek pievienots sekojošs patskanis
        //  lemjat -> lemjat / lem=jat (?) Man šķiet ka pirmais ir pareizāk. Jānoskaidro
        String lemma = "lemt";
        int lemma_paradigm = 15;
        String pronunciation = "lem=t";

        generateAllWordforms(lemma, lemma_paradigm, pronunciation);
    }



    public void generateAllWordforms(String lemma, int lemma_paradigm, String pronunciation) throws Exception {
        Analyzer a = new Analyzer();
        Morphotranscriber m = new Morphotranscriber();

        List<Paradigm> ps = a.suitableParadigms(lemma);
        ArrayList<Wordform> wfs = a.generateInflectionsFromParadigm(lemma, lemma_paradigm);
        Paradigm p = a.paradigms.getFirst();

        List<Wordform> wfs_pronunciations = m.transcribe(wfs, lemma, pronunciation, p);
        for (Wordform wf: wfs_pronunciations) {
            System.out.println(wf);
        }
    }



    @Test
    public void lvmfaToIPATest() throws IOException {
        Morphotranscriber m = new Morphotranscriber();
        String ipa = m.lvmfaToIpa("%vis\"a_ukstāk");
        String lfa = m.lvmfaToLfa("%vis\"a_ukstāk");
        System.out.println(ipa+" "+lfa);
    }
}