package pe.tuempuje.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import pe.tuempuje.app.domain.model.CvUpload
import pe.tuempuje.app.profile.MAX_PILOT_CV_BYTES

class SupabaseCvPolicyTest {
    @Test
    fun acceptsPdfAndBuildsIsolatedOwnerPath() {
        val upload = CvUpload("%PDF-valid".toByteArray(), "curriculum.pdf")
        SupabaseCvPolicy.validate("demo_user-123", upload)
        assertEquals("demo_user-123/12345678-abcd.pdf", SupabaseCvPolicy.path("demo_user-123", "12345678-abcd"))
    }

    @Test
    fun rejectsInvalidTypeOwnerAndOversizedFile() {
        assertThrows(IllegalArgumentException::class.java) {
            SupabaseCvPolicy.validate("demo_user-123", CvUpload("image".toByteArray(), "image.pdf"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SupabaseCvPolicy.validate("bad/user", CvUpload("%PDF-valid".toByteArray(), "cv.pdf"))
        }
        val oversized = ByteArray(MAX_PILOT_CV_BYTES + 1).also { "%PDF-".toByteArray().copyInto(it) }
        assertThrows(IllegalArgumentException::class.java) {
            SupabaseCvPolicy.validate("demo_user-123", CvUpload(oversized, "cv.pdf"))
        }
    }
}
