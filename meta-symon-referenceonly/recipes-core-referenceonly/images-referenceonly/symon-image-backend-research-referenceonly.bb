SUMMARY = "Symon backend with tools for converting and testing models"
DESCRIPTION = "The backend image plus ExLlamaV3's conversion and evaluation \
tools, and llmfit to see which models fit. Not for production."

require symon-image-backend.bb

IMAGE_CLASSES:append:pn-symon-image-backend-research = " extrausers"

IMAGE_INSTALL:append = " \
    llmfit \
    python3-exllamav3-tools \
"
