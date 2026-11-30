package br.com.juniando.blog.features.posts.services;

import br.com.juniando.blog.features.posts.configs.IndexConfig;
import br.com.juniando.blog.features.posts.models.Post;
import br.com.juniando.blog.features.posts.models.Reevaluation;
import br.com.juniando.blog.features.posts.models.Status;
import br.com.juniando.blog.features.posts.repositories.PostRepository;
import br.com.juniando.blog.features.uploads.services.S3Service;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final IndexConfig indexConfig;

    public PostService (PostRepository postRepository, IndexConfig indexConfig){
        this.postRepository = postRepository;
        this.indexConfig = indexConfig;
    }


    /**
     * Validate if necessary re evaluation the post considering dislikes
     * @param dislikes Long
     * @param likes Long
     * @param idPost Long
     * @return A enum with Status of the Post modified.
     */
    public Enum<Status> validationPostsDislikes (Long dislikes, Long likes, Long idPost) {

        double total = (double) dislikes + likes;
        double indexToValidation = (double) dislikes / total;
        if (indexToValidation >= indexConfig.getTotalDislikesAccepted() && dislikes >= indexConfig.getMinDislikes()) {
            if (postRepository.getReferenceById(idPost).getReevaluation().equals(Reevaluation.NEVER)) {
                updateReevaluation(idPost);
                return Status.UNDER_REEVALUATION;
            }
        }

        return Status.PUBLISHED;

    }

    /**
     * Modifies o Reevalution of the Post class to not created um loop of validationPostsDislikes method
     * @param idPost - Long
     * @return The Post object altered updated in database;
     */
    @Transactional
    public Post updateReevaluation (Long idPost) {

        var post = postRepository.findById(idPost).orElseThrow(() -> new EntityNotFoundException("Post not found with ID:" + idPost));
        post.setReevaluation(Reevaluation.ALREADY_EVALUATED);

        return postRepository.save(post);
    }

}
