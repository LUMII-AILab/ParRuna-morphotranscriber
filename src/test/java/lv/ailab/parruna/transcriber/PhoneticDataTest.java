package lv.ailab.parruna.transcriber;

import lv.semti.morphology.analyzer.Analyzer;
import lv.semti.morphology.analyzer.Word;
import lv.semti.morphology.analyzer.Wordform;
import lv.semti.morphology.lexicon.Paradigm;
import org.junit.Ignore;
import org.junit.Test;

import java.io.File;
import java.io.FileNotFoundException;
import java.net.URISyntaxException;
import java.util.*;
import java.util.stream.Stream;

public class PhoneticDataTest {
    private static final String TEST_FILE = "/parruna/phonetic_test_data.csv";


    public List<Wordform> generateWordformsParadigms(String word) throws Exception {
        System.out.println("_____________");
        System.out.println(word);
        Analyzer a = new Analyzer();
        List<Paradigm> ps = a.suitableParadigms(word);
        for (Paradigm p: ps) {
            System.out.println(p.getID() + " " + p.getName());
            List<Wordform> wfs = a.generateInflectionsFromParadigm(word, p.getID());
            return wfs;
        }
        return Collections.emptyList();
    }

    public List<List<String>> extractTests() {
        List<List<String>> tests = new ArrayList<>();

        try {
            File file = new File(
                    getClass().getResource(TEST_FILE).toURI()
            );

            // this gives you a 2-dimensional array of strings
            List<List<String>> lines = new ArrayList<>();
            Scanner inputStream;

            try {
                inputStream = new Scanner(file);

                while (inputStream.hasNext()) {
                    String line = inputStream.next();
                    String[] values = line.split(",");
                    // this adds the currently parsed line to the 2-dimensional string array
                    lines.add(Arrays.asList(values));
                }

                inputStream.close();
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            }


            tests = new ArrayList<>();

            // the following code lets you iterate through the 2-dimensional array
            int lineNo = 1;
            for (List<String> line : lines) {

                String wf_token = line.get(1);
                String wf_pronunciation = line.get(2);
                String lemma = line.get(3);
                String wf_tag = line.get(4);

                tests.add(Arrays.asList(wf_tag, wf_pronunciation, lemma, wf_tag));
            }

        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }

        return tests;
    }

    @Ignore
    @Test
    public void testFile() {
        Morphotranscriber m = new Morphotranscriber();

        // keep count of found matching wf/lemma combos
        // and pronunciation accuracy of them
        int total_lines = 0;
        int lemmas_with_paradigm = 0;
        int gold_pronunciations = 0;

        // Load all test cases
        List<List<String>> tests = extractTests();

        // Load pronunciation lexicon

        // Iterate over test cases
        for (List<String> test: tests) {

            // Reload all variables for code clarity
            String wf_token = test.get(0);
            String wf_pronunciation = test.get(1);
            String lemma = test.get(2);
            String wf_tag = test.get(3);

            try {
                // TODO: save and reuse generated wordforms, this is suboptimal

                // TODO: Fix the try/catch block wrapping all paradigms
                //  if one fails to match ending and morphology throws an error, the other potential paradigms aren't checked

                // Generate all paradigms of lemma
                Analyzer a = new Analyzer();
                List<Paradigm> ps = a.suitableParadigms(lemma);

                // Generate all wfs of lemma
                List<Wordform> wfs = generateWordformsParadigms(lemma);

                // Iterate over wfs to find matching one
                // Here we only have tag info in the test file
                // FIXME: For now lets naively assume that the orthography is enough (it isn't but...)
                for (Wordform wf: wfs) {
                    if (Objects.equals(wf.getToken(), wf_token)) {

                        // TODO: Add a separate function that searches the pronunciation CSV file
                        //  and extracts lemma pronunciations
                        // If pronunciation for word doesnt exist, set it to null
                        //  the transcribe function already accepts null pronunciations
                        //  it just means it will guess it with purely rules-based approach
                        String lemma_pronunciation = null;
                        List<Wordform> prons = new ArrayList<>();

                        // This here is the most important part as were actually testing the wf pronunciation gen here
                        for (Paradigm p: ps) {
                            prons = Stream.concat(prons.stream(), m.transcribe(List.of(wf), lemma, lemma_pronunciation, p).stream()).toList();
                        }

                        boolean isMatch = false;
                        for (Wordform pron: prons) {
                            if (Objects.equals(pron, wf_pronunciation)) {
                                isMatch = true;
                                break;
                            }
                        }
                        if (isMatch) gold_pronunciations += 1;

                        lemmas_with_paradigm += 1;
                    }
                }
            } catch (Exception _) {

            }

            total_lines += 1;
        }

        System.out.println("_______________");
        System.out.println("Total lines loaded: " + total_lines);
        System.out.println("Lines with matching paradigms: " + lemmas_with_paradigm);
        System.out.println("Accuracy: " + gold_pronunciations + "/" + lemmas_with_paradigm + " (" + gold_pronunciations/lemmas_with_paradigm*100 + "%)");
    }

    @Ignore
    @Test
    public void generateWfs() throws Exception {
        Analyzer a = new Analyzer();
        List<Paradigm> ps = a.suitableParadigms("celt");
        for (Paradigm p: ps) {
            System.out.println(p.getID());
        }
    }
}

