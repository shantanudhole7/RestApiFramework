package Conventions;

import org.junit.Test;

import static Assertion.Assertions.assertNoViolations;

/** Code-style convention test: every Java file must follow checkstyle.xml. Runs Checkstyle; calls no API. */
public class CodeStyleConventionsTest {

	@Test
	public void everyJavaFileFollowsTheCodeStyle() {
		assertNoViolations(
				"Verify every Java file follows checkstyle.xml",
				CodeStyleCheck.violations());
	}
}
